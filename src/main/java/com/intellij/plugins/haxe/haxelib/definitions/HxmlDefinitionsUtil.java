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
import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.hxml.psi.HXMLDefine;
import com.intellij.plugins.haxe.hxml.psi.HXMLValue;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.util.PsiTreeUtil;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Map;

@CustomLog
public class HxmlDefinitionsUtil {

  @Nullable
  public static HXMLFile findHxml(Module module, String projectHxml) {
    if (projectHxml == null) return null;
    Computable<HXMLFile> computable = () -> {
      VirtualFileSystem vfs = VirtualFileManager.getInstance().getFileSystem(LocalFileSystem.PROTOCOL);
      VirtualFile file = vfs.findFileByPath(projectHxml);
      if (file == null) return null;
      PsiFile projectFile = PsiManager.getInstance(module.getProject()).findFile(file);
      if (projectFile instanceof HXMLFile hxmlFile) {
        return hxmlFile;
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

  public static void processHxml(Module module, Map<String, String> defines, HXMLFile hxml) {
    if (hxml == null) return;
    Collection<HXMLDefine> hxmlDefines = PsiTreeUtil.findChildrenOfType(hxml, HXMLDefine.class);
    for (HXMLDefine define : hxmlDefines) {
      HXMLValue value = define.getValue();
      String[] split = value.getText().split("=");
      if (split.length == 1) {
        defines.put(split[0], "true");
      }else if (split.length == 2) {
        defines.put(split[0], split[1]);
      }else {
        log.warn("Define string resulted in more than 2 values after split : " + value);
        defines.put(split[0], "true");
      }
    }
  }

}
