package com.intellij.plugins.haxe.haxelib.definitions;

import consulo.application.Application;
import consulo.application.ApplicationManager;
import consulo.module.Module;
import consulo.application.progress.ProgressManager;
import consulo.application.util.function.Computable;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.VirtualFileSystem;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlDefineValue;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlHaxedefValue;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlHaxelibValue;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlUndefineValue;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.xml.language.psi.XmlDocument;
import consulo.xml.language.psi.XmlFile;
import consulo.xml.language.psi.XmlTag;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ProjectXmlDefinitionsUtil {

  @Nullable
  public static XmlFile findProjectXml(Module module, String projectXml) {
    if (projectXml == null) return null;
    Computable<XmlFile> computable = () -> {
      VirtualFileSystem vfs = VirtualFileManager.getInstance().getFileSystem(LocalFileSystem.PROTOCOL);
      VirtualFile file = vfs.findFileByPath(projectXml);
      if (file == null) return null;
      PsiFile projectFile = PsiManager.getInstance(module.getProject()).findFile(file);
      if (projectFile instanceof XmlFile xmlFile) {
        return xmlFile;
      }
      return null;
    };
      Application application = ApplicationManager.getApplication();
      if (!application.isDispatchThread() && application.isReadAccessAllowed()) {
        return computable.compute();
      }else {
        return ProgressManager.getInstance().runProcessWithProgressSynchronously(() ->
                 ApplicationManager.getApplication().isReadAccessAllowed() ? computable.compute() : application.runReadAction(computable),
               "Reading Project configuration",
               false, module.getProject());
   }
  }

  // TODO merge definition classes to avoid duplicated code like this
  public static List<ProjectXmlDefineValue> getDefinesFromProjectXmlFile(XmlFile xmlFile) {
    List<ProjectXmlDefineValue> defines = new ArrayList<>();
    XmlDocument document = xmlFile.getDocument();

    if (document != null) {
      XmlTag rootTag = document.getRootTag();
      if (rootTag != null) {
        XmlTag[] defineTags = rootTag.findSubTags("define");
        for (XmlTag defineTag : defineTags) {
          String name = defineTag.getAttributeValue("name");
          String ifValue = defineTag.getAttributeValue("if");
          String unlessValue = defineTag.getAttributeValue("unless");
          defines.add(new ProjectXmlDefineValue(name, ifValue, unlessValue));
        }
      }
    }
    return defines;
  }
  public static List<ProjectXmlHaxedefValue> getHaxeDefFromProjectXmlFile(XmlFile xmlFile) {
    List<ProjectXmlHaxedefValue> defines = new ArrayList<>();
    XmlDocument document = xmlFile.getDocument();

    if (document != null) {
      XmlTag rootTag = document.getRootTag();
      if (rootTag != null) {
        XmlTag[] defineTags = rootTag.findSubTags("haxedef");
        for (XmlTag defineTag : defineTags) {
          String name = defineTag.getAttributeValue("name");
          String ifValue = defineTag.getAttributeValue("if");
          String unlessValue = defineTag.getAttributeValue("unless");
          defines.add(new ProjectXmlHaxedefValue(name, ifValue, unlessValue));
        }
      }
    }
    return defines;
  }
  public static List<ProjectXmlUndefineValue> getUndefinesFromProjectXmlFile(XmlFile xmlFile) {
    List<ProjectXmlUndefineValue> defines = new ArrayList<>();
    XmlDocument document = xmlFile.getDocument();

    if (document != null) {
      XmlTag rootTag = document.getRootTag();
      if (rootTag != null) {
        XmlTag[] defineTags = rootTag.findSubTags("undefine");
        for (XmlTag defineTag : defineTags) {
          String name = defineTag.getAttributeValue("name");
          String ifValue = defineTag.getAttributeValue("if");
          String unlessValue = defineTag.getAttributeValue("unless");
          defines.add(new ProjectXmlUndefineValue(name, ifValue, unlessValue));
        }
      }
    }
    return defines;
  }



  public static List<ProjectXmlHaxelibValue> getLibsFromProjectXmlFile(XmlFile xmlFile) {
    List<ProjectXmlHaxelibValue> haxeLibData = new ArrayList<>();
    XmlDocument document = xmlFile.getDocument();

    if (document != null) {
      XmlTag rootTag = document.getRootTag();
      if (rootTag != null) {
        XmlTag[] haxelibTags = rootTag.findSubTags("haxelib");
        for (XmlTag haxelibTag : haxelibTags) {
          String name = haxelibTag.getAttributeValue("name");
          String version = haxelibTag.getAttributeValue("version");
          String ifValue = haxelibTag.getAttributeValue("if");
          String unlessValue = haxelibTag.getAttributeValue("unless");
          haxeLibData.add(new ProjectXmlHaxelibValue(name, version, ifValue, unlessValue));
        }
      }
    }
    return haxeLibData;
  }
}
