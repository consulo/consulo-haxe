package com.intellij.plugins.haxe.buildsystem.lime;

import com.intellij.plugins.haxe.buildsystem.ProjectXmlVocabulary;
import consulo.xml.language.psi.XmlDocument;
import consulo.xml.language.psi.XmlFile;
import consulo.xml.language.psi.XmlTag;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

@UtilityClass
public class LimeOpenFlUtil {

  /** Whether the file is a Lime or OpenFL project file: under a Lime extension with the lime-family shape. */
  public boolean isLimeFamilyFile(XmlFile file) {
    LimeProjectShape shape = shapeOf(file);
    return shape != null && shape.isLimeFamily();
  }

  /**
   * Whether the file is a library's include file in the Lime dialect: named as
   * lime looks for it in a library's folder, with a root lime reads, or rooted
   * in {@code <extension>} with a library or a source path declared.
   */
  public boolean isLibraryIncludeFile(XmlFile file) {
    LimeProjectShape shape = shapeOf(file);
    if (shape == null) return false;
    return ProjectXmlVocabulary.isLibraryIncludeFileName(file.getName())
           ? shape.hasToolRoot()
           : shape.isExtensionInclude();
  }

  public boolean isOpenFlFile(XmlFile file) {
    LimeProjectShape shape = shapeOf(file);
    return shape != null && shape.isOpenfl();
  }

  public boolean isLimeFile(XmlFile file) {
    LimeProjectShape shape = shapeOf(file);
    return shape != null && shape.isLime();
  }

  /** The file's shape, or null when its extension or its document rules it out. */
  @Nullable
  private LimeProjectShape shapeOf(XmlFile file) {
    if (!LimeProjectShape.hasFileExtension(file.getName())) return null;
    XmlDocument document = file.getDocument();
    XmlTag rootTag = document == null ? null : document.getRootTag();
    return rootTag == null ? null : LimeProjectShape.of(rootTag);
  }
}
