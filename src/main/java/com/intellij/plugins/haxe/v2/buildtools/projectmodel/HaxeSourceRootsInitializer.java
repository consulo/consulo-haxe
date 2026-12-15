package com.intellij.plugins.haxe.v2.buildtools.projectmodel;

import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInspector;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileType;
import com.intellij.plugins.haxe.v2.buildsystem.ProjectXmlParser;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.content.base.ExcludedContentFolderTypeProvider;
import consulo.language.content.LanguageContentFolderScopes;
import consulo.language.content.ProductionContentFolderTypeProvider;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.module.content.ModuleRootManager;
import consulo.module.content.layer.ContentEntry;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.project.Project;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * First-open setup for plain modules that contain haxe build files but have no
 * source roots configured yet (a folder opened directly, without a wizard):
 * the build files' classpaths become source roots and their output locations
 * become excluded folders. Modules that already have source roots are left
 * alone — the user's configuration wins.
 * <p>
 * Consulo: content entries of the module root models instead of the workspace
 * model; source roots are production content folders.
 */
public final class HaxeSourceRootsInitializer {

  record RootsPlan(String moduleName, List<String> sourceDirs, List<String> excludeDirs) {
  }

  private HaxeSourceRootsInitializer() {
  }

  /**
   * Plans in a smart-mode read action off the EDT, then applies on the EDT.
   * {@code onApplied} runs on the EDT afterwards (not when the project is disposed).
   */
  // Consulo: a non-blocking read action plus a callback instead of a suspend function
  public static void initialize(Project project, @Nullable Runnable onApplied) {
    ReadAction.nonBlocking(() -> plan(project))
      .inSmartMode(project)
      .expireWhen(project::isDisposed)
      .finishOnUiThread(Application::getDefaultModalityState, plans -> {
        applyPlans(project, plans);
        if (onApplied != null) {
          onApplied.run();
        }
      })
      .submitDefault();
  }

  /** Applies the plans to their modules' content entries. Call on the EDT. */
  static void applyPlans(Project project, List<RootsPlan> plans) {
    if (plans.isEmpty() || project.isDisposed()) return;
    WriteAction.run(() -> {
      for (RootsPlan plan : plans) {
        Module module = ModuleManager.getInstance(project).findModuleByName(plan.moduleName());
        if (module == null || module.isDisposed()) continue;
        ModifiableRootModel model = ModuleRootManager.getInstance(module).getModifiableModel();
        boolean changed = false;
        for (ContentEntry contentEntry : model.getContentEntries()) {
          changed |= applyToContentEntry(contentEntry, plan);
        }
        if (changed) {
          model.commit();
        }
        else {
          model.dispose();
        }
      }
    });
  }

  /** Whether the module still has no source roots — the state the first-open setup applies to. */
  public static boolean moduleHasNoSourceRoots(Project project, String moduleName) {
    Module module = ModuleManager.getInstance(project).findModuleByName(moduleName);
    if (module == null) return false;
    return ModuleRootManager.getInstance(module).getContentFolderUrls(LanguageContentFolderScopes.productionAndTest()).length == 0;
  }

  /**
   * The build file's classpath directories not covered by an existing source
   * root of the module (equal to or under one). A module whose MAIN sources
   * are configured can still have a tests build whose separate source tree
   * is unmarked — breakpoint resolution needs it marked, so the add/mark
   * offers gate on this instead of on the module having no roots at all.
   * Call in a read action.
   */
  public static List<String> uncoveredSourceDirs(Project project, String moduleName, HaxeBuildFile buildFile) {
    RootsPlan plan = planFor(project, moduleName, List.of(buildFile));
    if (plan == null) return List.of();
    Module module = ModuleManager.getInstance(project).findModuleByName(moduleName);
    if (module == null) return List.of();
    List<String> existingRoots = Arrays.stream(
        ModuleRootManager.getInstance(module).getContentFolderUrls(LanguageContentFolderScopes.productionAndTest()))
      .map(HaxeSourceRootsInitializer::localPath)
      .toList();
    return plan.sourceDirs().stream()
      .filter(dir -> existingRoots.stream().noneMatch(root -> FileUtil.isAncestor(root, dir, false)))
      .toList();
  }

  private static List<RootsPlan> plan(Project project) {
    List<RootsPlan> plans = new ArrayList<>();
    for (Module module : ModuleManager.getInstance(project).getModules()) {
      if (!moduleHasNoSourceRoots(project, module.getName())) continue;

      List<HaxeBuildFile> buildFiles = HaxeBuildFileScanner.scan(module);
      if (buildFiles.isEmpty()) continue;

      RootsPlan plan = planFor(project, module.getName(), buildFiles);
      if (plan != null) {
        plans.add(plan);
      }
    }
    return plans;
  }

  /** The build files' roots contribution: existing classpath dirs as sources, output locations as excludes. */
  @Nullable
  static RootsPlan planFor(Project project, String moduleName, List<HaxeBuildFile> buildFiles) {
    Set<String> sourceDirs = new LinkedHashSet<>();
    Set<String> excludeDirs = new LinkedHashSet<>();
    for (HaxeBuildFile buildFile : buildFiles) {
      VirtualFile directory = buildFile.file().getParent();
      if (directory == null) continue;
      // every --next section contributes: the module holds all sections' sources
      // and outputs, whichever section the tool window currently follows
      List<HaxeBuildFileInfo> sections = HaxeBuildFileInspector.inspectSections(project, buildFile);
      for (HaxeBuildFileInfo info : sections) {
        for (String classpath : info.classpaths()) {
          String resolved = resolveDirectory(directory, classpath);
          if (resolved != null) {
            sourceDirs.add(resolved);
          }
        }
        if (buildFile.type() == HaxeBuildFileType.HXML) {
          String output = info.targetOutput();
          if (output != null) {
            // the output FILE's directory, whether or not it exists yet
            String parent = new File(FileUtil.toSystemIndependentName(output)).getParent();
            excludeDirs.add(resolvePath(directory, parent != null ? parent : output));
          }
        }
      }
      switch (buildFile.type()) {
        case OPENFL, LIME, NMML -> {
          String appPath = appPath(buildFile.file());
          if (appPath != null) {
            excludeDirs.add(resolvePath(directory, appPath));
          }
        }
        default -> {
        }
      }
    }
    if (sourceDirs.isEmpty() && excludeDirs.isEmpty()) return null;
    return new RootsPlan(moduleName, List.copyOf(sourceDirs), List.copyOf(excludeDirs));
  }

  @Nullable
  private static String appPath(VirtualFile file) {
    try {
      return ProjectXmlParser.parseAppPath(VirtualFileUtil.loadText(file));
    }
    catch (IOException e) {
      // Consulo: loadText is checked in Java; an unreadable file contributes no excludes
      return null;
    }
  }

  /** An existing directory resolved against the build file's directory, or null. */
  @Nullable
  private static String resolveDirectory(VirtualFile base, String relative) {
    VirtualFile resolved = base.findFileByRelativePath(FileUtil.toSystemIndependentName(relative.trim()));
    return resolved != null && resolved.isDirectory() ? resolved.getPath() : null;
  }

  /** A path resolved against the build file's directory; output dirs may not exist yet. */
  private static String resolvePath(VirtualFile base, String relative) {
    String clean = FileUtil.toSystemIndependentName(relative.trim());
    return FileUtil.isAbsolute(clean) ? clean : base.getPath() + "/" + clean;
  }

  private static String localPath(String url) {
    return VirtualFileUtil.urlToPath(url);
  }

  private static boolean applyToContentEntry(ContentEntry contentEntry, RootsPlan plan) {
    String rootPath = localPath(contentEntry.getUrl());
    Set<String> existingSources = new HashSet<>(Arrays.asList(contentEntry.getFolderUrls(LanguageContentFolderScopes.productionAndTest())));
    Set<String> existingExcludes = new HashSet<>(Arrays.asList(contentEntry.getFolderUrls(LanguageContentFolderScopes.excluded())));

    List<String> newSources = plan.sourceDirs().stream()
      .filter(dir -> FileUtil.isAncestor(rootPath, dir, false))
      .map(VirtualFileUtil::pathToUrl)
      .filter(url -> !existingSources.contains(url))
      .distinct()
      .toList();
    List<String> newExcludes = plan.excludeDirs().stream()
      .filter(dir -> FileUtil.isAncestor(rootPath, dir, true))
      .map(VirtualFileUtil::pathToUrl)
      .filter(url -> !existingExcludes.contains(url))
      .distinct()
      .toList();
    if (newSources.isEmpty() && newExcludes.isEmpty()) return false;

    for (String url : newSources) {
      contentEntry.addFolder(url, ProductionContentFolderTypeProvider.getInstance());
    }
    for (String url : newExcludes) {
      contentEntry.addFolder(url, ExcludedContentFolderTypeProvider.getInstance());
    }
    return true;
  }
}
