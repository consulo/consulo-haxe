package com.intellij.plugins.haxe.ide.inspections.buildfiles;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.project.Project;
import consulo.document.util.TextRange;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.hxml.psi.HXMLLib;
import com.intellij.plugins.haxe.hxml.psi.HXMLValue;
import com.intellij.plugins.haxe.hxml.psi.HXMLVisitor;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeLibDependency;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeProjectXmlFiles;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeInstalledLibraries;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeInstalledLibraries.InstalledLibrary;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeInstalledLibraries.LibraryStatus;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxelibMutations;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.xml.language.psi.XmlElementVisitor;
import consulo.xml.language.psi.XmlAttributeValue;
import consulo.xml.language.psi.XmlTag;
import consulo.util.collection.ContainerUtil;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/// A `-lib` line or `<haxelib name>` naming a library haxelib has not
/// installed, or not in the pinned version. It reads the installed picture
/// the tool window shows ([HaxeInstalledLibraries]): until the first fetch
/// lands it reports nothing and requests one, and a landed fetch re-runs it.
/// The quick fix is the tool window's install.
@ExtensionImpl
public class HaxeMissingLibraryInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public String getShortName() {
    return "HaxeMissingLibrary";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.missing.library.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.build.files");
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  private static final String HAXELIB_TAG = "haxelib";

  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    PsiFile file = holder.getFile();
    boolean buildFile = file instanceof HXMLFile || HaxeProjectXmlFiles.isProjectXml(file);
    if (!buildFile) return PsiElementVisitor.EMPTY_VISITOR;

    Map<String, InstalledLibrary> installed = installedPicture(file.getProject());
    if (installed == null) return PsiElementVisitor.EMPTY_VISITOR;
    MissingLibraryReporter reporter = new MissingLibraryReporter(holder, installed);
    return file instanceof HXMLFile ? new HxmlLibraryVisitor(reporter) : new ProjectXmlLibraryVisitor(reporter);
  }

  /** The installed picture as last fetched; null while there is none, with a fetch requested that re-runs the inspection when it lands. */
  @Nullable
  private static Map<String, InstalledLibrary> installedPicture(Project project) {
    HaxeInstalledLibraries libraries = HaxeInstalledLibraries.getInstance(project);
    Map<String, InstalledLibrary> installed = libraries.snapshot();
    if (installed == null) libraries.refreshAsync();
    return installed;
  }

  /** Registers a problem for each dependency the installed picture lacks, with the install as its fix. */
  private record MissingLibraryReporter(ProblemsHolder holder, Map<String, InstalledLibrary> installed) {

    void check(PsiElement element, TextRange nameRange, HaxeLibDependency library) {
      LibraryStatus status = HaxeInstalledLibraries.status(installed, library);
      if (status.installed()) return;
      InstallLibraryFix fix = new InstallLibraryFix(library.name(), library.version(), status.selectedVersion());
      holder.registerProblem(element, nameRange, message(library, status), fix);
    }

    /** Names the missing version when the library itself is installed. */
    private static String message(HaxeLibDependency library, LibraryStatus status) {
      if (status.selectedVersion() != null) {
        return HaxeBundle.message("haxe.inspections.missing.library.version.message", library.name(), library.version());
      }
      return HaxeBundle.message("haxe.inspections.missing.library.message", library.name());
    }
  }

  private static final class HxmlLibraryVisitor extends HXMLVisitor {
    private final MissingLibraryReporter reporter;

    private HxmlLibraryVisitor(MissingLibraryReporter reporter) {
      this.reporter = reporter;
    }

    @Override
    public void visitLib(HXMLLib lib) {
      HXMLValue value = ContainerUtil.getFirstItem(lib.getValueList());
      if (value == null) return;
      HaxeLibDependency library = HaxeLibDependency.parse(librarySpec(value.getText()));
      reporter.check(value, TextRange.from(0, library.name().length()), library);
    }

    /// The `name[:version]` part of the value: the lexer keeps a trailing comment inside the value token.
    private static String librarySpec(String valueText) {
      int end = StringUtil.indexOfAny(valueText, " \t");
      return end < 0 ? valueText : valueText.substring(0, end);
    }
  }

  private static final class ProjectXmlLibraryVisitor extends XmlElementVisitor {
    private final MissingLibraryReporter reporter;

    private ProjectXmlLibraryVisitor(MissingLibraryReporter reporter) {
      this.reporter = reporter;
    }

    @Override
    public void visitXmlTag(XmlTag tag) {
      if (!HAXELIB_TAG.equalsIgnoreCase(tag.getLocalName())) return;
      XmlAttributeValue name = HaxeXmlAttributeValues.nameAttributeValue(tag);
      if (name == null || name.getValue().isBlank()) return;
      HaxeLibDependency library = new HaxeLibDependency(name.getValue(), StringUtil.nullize(tag.getAttributeValue("version")));
      reporter.check(name, HaxeXmlAttributeValues.valueRange(name), library);
    }
  }

  /** Runs the tool window's install for the library; the library sync afterwards refreshes the installed picture and with it this inspection. */
  private static final class InstallLibraryFix implements LocalQuickFix {
    private final String name;
    private final @Nullable String version;
    private final @Nullable String selectedVersion;

    private InstallLibraryFix(String name, @Nullable String version, @Nullable String selectedVersion) {
      this.name = name;
      this.version = version;
      this.selectedVersion = selectedVersion;
    }

    @Override
    public LocalizeValue getName() {
      return HaxeBundle.messageValue("haxe.inspections.missing.library.fix", name);
    }


    public String getFamilyName() {
      return HaxeBundle.message("haxe.inspections.missing.library.fix.family");
    }

    @Override
    public boolean startInWriteAction() {
      return false;
    }


    @Override
    public void applyFix(Project project, ProblemDescriptor descriptor) {
      HaxelibMutations.install(project, name, version, selectedVersion);
    }
  }
}
