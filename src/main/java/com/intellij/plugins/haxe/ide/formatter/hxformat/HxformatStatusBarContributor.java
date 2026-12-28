package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.ui.ex.OpenSourceUtil;
import consulo.ui.ex.action.AnAction;
import consulo.navigation.OpenFileDescriptor;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyle;
import consulo.haxe.localize.HaxeCodeStyleBundleLocalize;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleStatusBarUIContributor;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import consulo.ui.image.Image;
import consulo.navigation.OpenFileDescriptorFactory;
import consulo.localize.LocalizeValue;

/**
 * The code style status bar widget entry shown while a project hxformat.json
 * governs the current file: names the config, opens it, and offers the same
 * opt-out as {@link HaxeCodeStyle#USE_PROJECT_HXFORMAT}.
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
    AnAction openConfig = DumbAwareAction.create(HaxeCodeStyleBundleLocalize.hxformatStatusBarOpenConfig(),
                                                 e -> OpenSourceUtil.navigate(project, true, OpenFileDescriptorFactory.getInstance(project).newBuilder(configFile).build()));
    return new AnAction[]{openConfig};
  }

  @Override
  public LocalizeValue getTooltip() {
    return HaxeCodeStyleBundleLocalize.hxformatStatusBarTooltip(configFile.getPresentableUrl());
  }

  @Override
  public LocalizeValue getStatusText(PsiFile psiFile) {
    return HaxeCodeStyleBundleLocalize.hxformatStatusBarText();
  }

  @Override
  public Image getIcon() {
    return HaxeIcons.VSHAXE;
  }

  @Override
  public @Nullable AnAction createDisableAction(Project project) {
    return DumbAwareAction.create(HaxeCodeStyleBundleLocalize.hxformatStatusBarDisable(),
                                  e -> HxformatConfigs.getInstance(project).setIntegrationEnabled(false));
  }
}
