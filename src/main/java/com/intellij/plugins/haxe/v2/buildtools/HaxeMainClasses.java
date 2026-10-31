package com.intellij.plugins.haxe.v2.buildtools;

import consulo.project.Project;
import com.intellij.openapi.util.Key;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInspector;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileType;
import com.intellij.plugins.haxe.v2.buildsystem.HxmlFileParser;
import com.intellij.plugins.haxe.v2.buildsystem.ProjectXmlParser;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.application.util.CachedValue;
import consulo.application.util.CachedValueProvider;
import consulo.application.util.CachedValuesManager;
import consulo.language.psi.PsiUtilCore;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The class a build starts from: an hxml's {@code -main} type path looked up
 * in the class paths of the section that declares it, a Lime project's
 * {@code <app main>} in its declared sources, in the order the compiler
 * searches them. A project-wide lookup by name would take whichever module's
 * class of that name it met first.
 */
public final class HaxeMainClasses {

  /** A class a build starts from: the file declaring it and its name. */
  private record EntryClass(VirtualFile file, String name) {
  }

  private static final Key<CachedValue<Set<EntryClass>>> ENTRY_CLASSES_KEY = Key.create("haxe.entry.classes");

  private HaxeMainClasses() {
  }

  /**
   * Whether a known build starts from the class: the {@code -main} or
   * {@code --run} class of any hxml section, or a Lime-family project's
   * {@code <app main>}, tests builds included. The project's set is rebuilt
   * when a build input or the file tree changes, never on a Haxe source edit.
   * Read action.
   */
  public static boolean isEntryClass(HaxeClass haxeClass) {
    VirtualFile file = PsiUtilCore.getVirtualFile(haxeClass);
    String name = haxeClass.getName();
    if (file == null || name == null) return false;
    return entryClasses(haxeClass.getProject()).contains(new EntryClass(file, name));
  }

  /** What a cache of the classes builds start from depends on: the build inputs and the file tree. */
  public static Object[] mainClassDependencies(Project project) {
    List<Object> dependencies = new ArrayList<>(List.of(HaxeBuildInputs.getInstance(project).dependencies()));
    // a main class file created, deleted or moved changes what a build's main resolves to
    dependencies.add(VirtualFileManager.VFS_STRUCTURE_MODIFICATIONS);
    return dependencies.toArray();
  }

  private static Set<EntryClass> entryClasses(Project project) {
    CachedValuesManager cachedValues = CachedValuesManager.getManager(project);
    return cachedValues.getCachedValue(project, ENTRY_CLASSES_KEY, () -> entryClassesResult(project), false);
  }

  private static CachedValueProvider.Result<Set<EntryClass>> entryClassesResult(Project project) {
    return CachedValueProvider.Result.create(collectEntryClasses(project), mainClassDependencies(project));
  }

  private static Set<EntryClass> collectEntryClasses(Project project) {
    Set<EntryClass> entries = new HashSet<>();
    Set<VirtualFile> seen = new HashSet<>();
    for (String containerId : HaxeContainers.containerIds(project)) {
      for (HaxeBuildFile buildFile : HaxeKnownBuildFiles.forContainer(project, containerId)) {
        if (!seen.add(buildFile.file())) continue;
        for (HaxeClass entryClass : entryClassesOf(project, buildFile)) {
          VirtualFile file = PsiUtilCore.getVirtualFile(entryClass);
          String name = entryClass.getName();
          if (file != null && name != null) entries.add(new EntryClass(file, name));
        }
      }
    }
    return entries;
  }

  /** Every class the build starts from: one per hxml section, a project file's {@code <app main>}. */
  private static List<HaxeClass> entryClassesOf(Project project, HaxeBuildFile buildFile) {
    if (buildFile.type() != HaxeBuildFileType.HXML) {
      HaxeClass mainClass = mainClassOf(project, buildFile);
      return mainClass == null ? List.of() : List.of(mainClass);
    }
    List<HaxeClass> classes = new ArrayList<>();
    List<String> sections = HaxeBuildFileInspector.sectionContents(project, buildFile.file());
    for (int index = 0; index < sections.size(); index++) {
      String typePath = HxmlFileParser.entryClass(sections.get(index));
      if (typePath != null && find(project, buildFile, index, typePath) instanceof HaxeClass entryClass) {
        classes.add(entryClass);
      }
    }
    return classes;
  }

  /** The class the build's selected section or target starts from; null when it names none or no class path holds it. Read action. */
  @Nullable
  public static HaxeClass mainClassOf(Project project, HaxeBuildFile buildFile) {
    String typePath = mainTypePath(project, buildFile);
    if (typePath == null) return null;
    return find(project, buildFile, -1, typePath) instanceof HaxeClass mainClass ? mainClass : null;
  }

  /** The type path the build starts from: an hxml section's {@code -main}, a Lime project's {@code <app main>}; else null. */
  @Nullable
  private static String mainTypePath(Project project, HaxeBuildFile buildFile) {
    String content = HaxeBuildSections.selectedSectionContent(project, buildFile);
    if (content == null) return null;
    if (buildFile.type() == HaxeBuildFileType.HXML) return HxmlFileParser.mainClass(content);
    return LimeProjects.isLimeFamily(buildFile.type()) ? ProjectXmlParser.parseAppMain(content) : null;
  }

  /**
   * The class {@code typePath} names in the hxml section with the given
   * index (-1: the selected section), or in a project file's declared
   * sources, else the module file of that path; null when no class path
   * holds it. Call in a read action.
   */
  @Nullable
  public static PsiElement find(Project project,
                                HaxeBuildFile buildFile,
                                int sectionIndex,
                                String typePath) {
    List<String> classpaths = classpathsOf(project, buildFile, sectionIndex);
    if (classpaths == null) return null;

    PsiManager psiManager = PsiManager.getInstance(project);
    for (String directory : searchOrder(project, buildFile, classpaths)) {
      PsiElement type = typeIn(psiManager, directory, typePath);
      if (type != null) return type;
    }
    return null;
  }

  /** The declared class paths: the hxml section's (-1: the selected one), a project file's sources; null when unreadable. */
  @Nullable
  private static List<String> classpathsOf(Project project, HaxeBuildFile buildFile, int sectionIndex) {
    if (buildFile.type() != HaxeBuildFileType.HXML) return HaxeBuildSections.inspectSelected(project, buildFile).classpaths();
    List<String> sections = HaxeBuildFileInspector.sectionContents(project, buildFile.file());
    if (sections.isEmpty()) return null;
    int index = sectionIndex >= 0 && sectionIndex < sections.size()
                ? sectionIndex
                : HaxeBuildSections.selectedIndex(project, buildFile.file(), sections);
    return HxmlFileParser.parse(sections.get(index)).classpaths();
  }

  /**
   * The section's class path directories in the compiler's search order: the
   * last declared {@code -cp} first, then the work directory (the implicit
   * class path), then the module's library roots.
   */
  private static Set<String> searchOrder(Project project,
                                         HaxeBuildFile buildFile,
                                         List<String> classpaths) {
    VirtualFile anchor = HaxeBuildWorkDirectories.anchor(project, buildFile.file());
    if (anchor == null) return Set.of();
    Set<String> directories = new LinkedHashSet<>();
    for (VirtualFile declared : HaxeBuildClasspaths.resolvedDirectories(anchor, classpaths).reversed()) {
      directories.add(declared.getPath());
    }
    directories.addAll(HaxeBuildClasspaths.sourceDirectories(project, buildFile, classpaths));
    return directories;
  }

  /**
   * The type path's class in one class path directory: the class of module
   * {@code pack/Name.hx} (the module file when it declares no such class), or
   * the type {@code Name} declared in module {@code pack.hx}.
   */
  @Nullable
  private static PsiElement typeIn(PsiManager psiManager, String directory, String typePath) {
    String typeName = StringUtil.getShortName(typePath);
    PsiFile module = moduleFile(psiManager, directory, typePath);
    if (module != null) {
      HaxeClass declared = HaxeResolveUtil.findComponentDeclaration(module, typeName);
      return declared != null ? declared : module;
    }
    String enclosingModulePath = StringUtil.getPackageName(typePath);
    if (enclosingModulePath.isEmpty()) return null;
    PsiFile enclosingModule = moduleFile(psiManager, directory, enclosingModulePath);
    return enclosingModule == null ? null : HaxeResolveUtil.findComponentDeclaration(enclosingModule, typeName);
  }

  @Nullable
  private static PsiFile moduleFile(PsiManager psiManager, String directory, String modulePath) {
    String path = directory + "/" + modulePath.replace('.', '/') + ".hx";
    VirtualFile file = LocalFileSystem.getInstance().findFileByPath(path);
    return file == null ? null : psiManager.findFile(file);
  }
}
