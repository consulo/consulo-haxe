package com.intellij.plugins.haxe.ide.inspections.buildfiles;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.ProblemsHolder;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.buildsystem.ProjectXmlVocabulary;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeProjectXmlFiles;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildFileIncludes;
import consulo.language.psi.PsiElementVisitor;
import consulo.language.psi.PsiFile;
import consulo.xml.language.psi.XmlElementVisitor;
import consulo.xml.language.psi.XmlAttribute;
import consulo.xml.language.psi.XmlAttributeValue;
import consulo.xml.language.psi.XmlTag;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/// An `<include path>` (legacy `name`) of a Lime, OpenFL or NME project file,
/// or of a library's include file, naming nothing on disk: the path itself, or a folder without the
/// include.lime / include.nmml / include.xml Lime picks inside it. Paths
/// resolve against the project file's folder ([HaxeBuildFileIncludes#includeFile]).
/// A `${...}` path takes Lime's substitution and is not checked;
/// `<include haxelib>` names a library, not a path.
@ExtensionImpl
public class HaxeMissingIncludeFileInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public String getShortName() {
    return "HaxeMissingIncludeFile";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.missing.include.name");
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


  @Override
  public PsiElementVisitor buildVisitor(ProblemsHolder holder, boolean isOnTheFly) {
    PsiFile file = holder.getFile();
    if (!HaxeProjectXmlFiles.isProjectOrLibraryIncludeXml(file)) return PsiElementVisitor.EMPTY_VISITOR;
    VirtualFile folder = HaxeProjectXmlFiles.folderOf(file);
    return folder == null ? PsiElementVisitor.EMPTY_VISITOR : new IncludeVisitor(holder, folder);
  }

  private static final class IncludeVisitor extends XmlElementVisitor {
    private final ProblemsHolder holder;
    private final VirtualFile folder;

    private IncludeVisitor(ProblemsHolder holder, VirtualFile folder) {
      this.holder = holder;
      this.folder = folder;
    }

    @Override
    public void visitXmlTag(XmlTag tag) {
      if (!ProjectXmlVocabulary.INCLUDE_ELEMENT.equalsIgnoreCase(tag.getLocalName())) return;
      if (tag.getAttribute(ProjectXmlVocabulary.HAXELIB_ATTRIBUTE) != null) return;
      XmlAttribute pathAttribute = ProjectXmlVocabulary.pathAttribute(tag);
      XmlAttributeValue pathValue = pathAttribute == null ? null : pathAttribute.getValueElement();
      if (pathValue == null) return;
      String path = pathValue.getValue().trim();
      if (path.isEmpty() || ProjectXmlVocabulary.isToolExpanded(path)) return;
      if (HaxeBuildFileIncludes.includeFile(folder, path) != null) return;
      String message = HaxeBundle.message("haxe.inspections.missing.include.message", path);
      holder.registerProblem(pathValue, HaxeXmlAttributeValues.valueRange(pathValue), message);
    }  }
}
