package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.ui.ex.OpenSourceUtil;
import consulo.ui.ex.action.AnAction;
import consulo.navigation.OpenFileDescriptor;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeCodeStyleBundle;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyleSettings;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleStatusBarUIContributor;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.ui.image.Image;
import consulo.navigation.OpenFileDescriptorFactory;
import consulo.localize.LocalizeValue;

/**
 * The code style status bar widget entry shown while a project hxformat.json
 * governs the current file: names the config, opens it, and offers the same
 * opt-out as {@link HaxeCodeStyleSettings#USE_PROJECT_HXFORMAT}.
 */
class HxformatStatusBarContributor implements CodeStyleStatusBarUIContributor {

  private final VirtualFile configFile;

  HxformatStatusBarContributor(VirtualFile configFile) {
    this.configFile = configFile;
  }

  @Override
  public boolean areActionsAvailable(VirtualFile file) {
    return true;
  }

  @Override
  public AnAction @Nullable [] getActions(PsiFile file) {
    Project project = file.getProject();
    AnAction openConfig = DumbAwareAction.create(HaxeCodeStyleBundle.message("hxformat.status.bar.open.config"),
                                                 e -> OpenSourceUtil.navigate(project, true, OpenFileDescriptorFactory.getInstance(project).newBuilder(configFile).build()));
    return new AnAction[]{openConfig};
  }

  @Override
  public LocalizeValue getTooltip() {
    return HaxeCodeStyleBundle.messageValue("hxformat.status.bar.tooltip", configFile.getPresentableUrl());
  }

  @Override
  public LocalizeValue getStatusText(PsiFile psiFile) {
    return HaxeCodeStyleBundle.messageValue("hxformat.status.bar.text");
  }

  @Override
  public Image getIcon() {
    return HaxeIcons.VSHAXE;
  }

  @Override
  public @Nullable AnAction createDisableAction(Project project) {
    String text = HaxeCodeStyleBundle.message("hxformat.status.bar.disable");
    return DumbAwareAction.create(text, e -> HxformatConfigs.getInstance(project).setIntegrationEnabled(false));
  }
}
