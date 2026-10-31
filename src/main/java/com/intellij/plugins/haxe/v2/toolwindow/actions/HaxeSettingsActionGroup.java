package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.application.AllIcons;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.configurable.Configurable;
import consulo.ide.setting.ShowSettingsUtil;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.settings.ui.HaxeBuildToolsConfigurable;
import com.intellij.plugins.haxe.v2.compiler.settings.ui.HaxeCompilerConfigurable;

/**
 * Tool window gear button (like Gradle's): quick navigation to the Haxe settings pages.
 */
public final class HaxeSettingsActionGroup extends DefaultActionGroup {

  public HaxeSettingsActionGroup() {
    super(HaxeBundle.message("haxe.toolwindow.settings.group"), true);
    getTemplatePresentation().setIcon(AllIcons.General.GearPlain);
    add(new OpenSettingsAction(HaxeBundle.message("haxe.toolwindow.settings.build.tools"), HaxeBuildToolsConfigurable.class));
    add(new OpenSettingsAction(HaxeBundle.message("haxe.toolwindow.settings.compiler"), HaxeCompilerConfigurable.class));
  }

  private static final class OpenSettingsAction extends DumbAwareAction {
    private final Class<? extends Configurable> configurableClass;

    OpenSettingsAction(String text, Class<? extends Configurable> configurableClass) {
      super(text);
      this.configurableClass = configurableClass;
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
      Project project = e.getProject();
      if (project != null) {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, configurableClass);
      }
    }

    @Override
    public void update(AnActionEvent e) {
      e.getPresentation().setEnabled(e.getProject() != null);
    }

    @Override
    public ActionUpdateThread getActionUpdateThread() {
      return ActionUpdateThread.BGT;
    }
  }
}
