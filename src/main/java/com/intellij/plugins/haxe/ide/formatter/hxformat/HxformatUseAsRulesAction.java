package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.ui.ex.action.AnActionEvent;
import consulo.language.editor.CommonDataKeys;
import consulo.ui.ex.action.ToggleAction;
import consulo.application.dumb.DumbAware;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;

/**
 * A context-menu toggle on an hxformat.json. Checking it switches the
 * hxformat integration on; while a scheme opts out, the status bar entry and
 * the settings page warning are hidden as well. It also makes the file the
 * project's fallback config, used whenever no hxformat.json sits above a
 * source file. A config found by the upward search still wins, as in the
 * CLI. Unchecking only clears the fallback; the integration stays on,
 * because the settings checkbox controls it.
 */
@ActionImpl(id = "Haxe.UseFormattingRules", parents = @ActionParentRef(@ActionRef(id = "ProjectViewPopupMenu")))
public final class HxformatUseAsRulesAction extends ToggleAction implements DumbAware {


  @Override
  public void update(AnActionEvent e) {
    super.update(e);
    e.getPresentation().setEnabledAndVisible(configFile(e) != null);
  }

  @Override
  public boolean isSelected(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = configFile(e);
    if (project == null || file == null) return false;
    return file.getUrl().equals(HxformatConfigs.getInstance(project).overrideConfigUrl());
  }

  @Override
  public void setSelected(AnActionEvent e, boolean state) {
    Project project = e.getData(Project.KEY);
    VirtualFile file = configFile(e);
    if (project == null || file == null) return;
    HxformatConfigs configs = HxformatConfigs.getInstance(project);
    if (state) {
      configs.setIntegrationEnabled(true);
    }
    configs.setOverrideConfigUrl(state ? file.getUrl() : null);
  }

  @Nullable
  private static VirtualFile configFile(AnActionEvent e) {
    if (e.getData(Project.KEY) == null) return null;
    VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
    boolean isConfig = file != null && !file.isDirectory()
                       && HaxeToolConfigs.FORMATTER_CONFIG_NAME.equals(file.getName());
    return isConfig ? file : null;
  }
}
