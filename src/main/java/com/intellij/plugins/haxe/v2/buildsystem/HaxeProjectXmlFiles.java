package com.intellij.plugins.haxe.v2.buildsystem;

import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.buildsystem.lime.LimeOpenFlUtil;
import consulo.language.psi.PsiFile;
import consulo.xml.language.psi.XmlFile;
import org.jspecify.annotations.Nullable;

/** Lime, OpenFL and NME project files as PSI: which XML files qualify, and the folder their paths resolve against. */
public final class HaxeProjectXmlFiles {

  private HaxeProjectXmlFiles() {
  }

  /** Whether the plugin classifies the file as a Lime, OpenFL or NME project file ({@link HaxeBuildFileScanner#detectType}). */
  public static boolean isProjectXml(PsiFile file) {
    VirtualFile virtualFile = file.getOriginalFile().getVirtualFile();
    return file instanceof XmlFile && virtualFile != null && HaxeBuildFileScanner.detectType(file.getProject(), virtualFile) != null;
  }

  /**
   * Whether lime reads the file as project content: a project file
   * ({@link #isProjectXml}) or a library's include file, whose paths resolve
   * against its own folder the same way.
   */
  public static boolean isProjectOrLibraryIncludeXml(PsiFile file) {
    return isProjectXml(file) || (file instanceof XmlFile xmlFile && LimeOpenFlUtil.isLibraryIncludeFile(xmlFile));
  }

  /** The project file's folder, which its relative paths resolve against; null for a file without one. */
  @Nullable
  public static VirtualFile folderOf(PsiFile file) {
    VirtualFile virtualFile = file.getOriginalFile().getVirtualFile();
    return virtualFile == null ? null : virtualFile.getParent();
  }
}
