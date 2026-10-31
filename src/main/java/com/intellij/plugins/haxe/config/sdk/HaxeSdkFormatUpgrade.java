package com.intellij.plugins.haxe.config.sdk;

import consulo.application.ApplicationManager;
import consulo.ui.ModalityState;
import consulo.application.WriteAction;
import consulo.project.Project;
import com.intellij.openapi.projectRoots.ProjectJdkTable;
import consulo.content.bundle.Sdk;
import com.intellij.openapi.startup.ProjectActivity;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import consulo.util.collection.ContainerUtil;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jspecify.annotations.Nullable;

import java.util.List;
import consulo.util.concurrent.coroutine.Continuation;
import consulo.annotation.component.ExtensionImpl;

/**
 * Rewrites Haxe SDK entries stored by an older plugin version in the current
 * format. Until an entry is committed again, the platform logs a "HaxeSdkData
 * mismatch" error on every save.
 */
@ExtensionImpl
public class HaxeSdkFormatUpgrade implements ProjectActivity {

  @Nullable
  @Override
  public Object execute(Project project, Continuation<? super Unit> continuation) {
    if (!HaxeReadActions.compute(HaxeSdkFormatUpgrade::sdksInOldFormat).isEmpty()) {
      ApplicationManager.getApplication().invokeLater(HaxeSdkFormatUpgrade::rewriteSdksInOldFormat, ModalityState.nonModal());
    }
    return null;
  }

  /** Commits every Haxe SDK still stored in an older format; the commit writes the current one. */
  static void rewriteSdksInOldFormat() {
    WriteAction.run(() -> sdksInOldFormat().forEach(sdk -> sdk.getSdkModificator().commitChanges()));
  }

  private static List<Sdk> sdksInOldFormat() {
    List<Sdk> sdks = ProjectJdkTable.getInstance().getSdksOfType(HaxeSdkType.getInstance());
    return ContainerUtil.filter(sdks, HaxeSdkFormatUpgrade::isStoredInOldFormat);
  }

  private static boolean isStoredInOldFormat(Sdk sdk) {
    return sdk.getSdkAdditionalData() instanceof HaxeSdkData data && data.isStoredInOldFormat();
  }
}
