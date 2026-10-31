package com.intellij.plugins.haxe.v2.toolwindow.actions;

import com.intellij.plugins.haxe.v2.buildtools.HaxeContainers;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeEnvironmentStore;
import icons.HaxeIcons;
import consulo.application.AllIcons;
import consulo.ide.impl.idea.ide.util.PropertiesComponent;
import consulo.ui.ex.action.ActionUpdateThread;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.ui.ex.awt.Messages;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeConsoleCommandRunner;
import consulo.process.cmd.ParametersListUtil;

import java.util.ArrayList;
import java.util.List;
import consulo.component.PropertiesComponent;

/**
 * Tool window "Execute Haxe Command" button (the Gradle/Maven "execute" equivalent).
 * Prompts for compiler arguments and runs haxe with them in a console.
 */
public final class HaxeExecuteCommandAction extends DumbAwareAction {

  private static final String LAST_COMMAND_KEY = "haxe.v2.toolwindow.last.command";
  /** -version, not --version: haxe 3.x knows only the single-dash form, and haxe 5 still accepts it. */
  private static final String DEFAULT_ARGUMENTS = "-version";

  public HaxeExecuteCommandAction() {
    super(HaxeBundle.message("haxe.toolwindow.execute.text"),
          HaxeBundle.message("haxe.toolwindow.execute.description"),
          AllIcons.Actions.Execute);
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getProject();
    if (project == null) return;

    PropertiesComponent properties = PropertiesComponent.getInstance(project);
    String lastArguments = properties.getValue(LAST_COMMAND_KEY, DEFAULT_ARGUMENTS);
    String arguments = Messages.showInputDialog(project,
                                                HaxeBundle.message("haxe.toolwindow.execute.prompt"),
                                                HaxeBundle.message("haxe.toolwindow.execute.title"),
                                                HaxeIcons.HAXE_LOGO,
                                                lastArguments,
                                                null);
    if (StringUtil.isEmptyOrSpaces(arguments)) return;
    properties.setValue(LAST_COMMAND_KEY, arguments);

    // the project node's container: its environment SDK, else the Build Tools default
    String containerId = HaxeContainers.projectNodeContainerId(project);
    String sdkName = HaxeEnvironmentStore.getInstance(project).getSdkName(containerId);
    List<String> command = new ArrayList<>();
    command.add(HaxeToolPathResolver.resolveHaxeExecutable(project, sdkName));
    command.addAll(ParametersListUtil.parse(arguments.trim()));
    HaxeConsoleCommandRunner.run(project, containerId, "haxe " + arguments.trim(), command, project.getBasePath());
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
