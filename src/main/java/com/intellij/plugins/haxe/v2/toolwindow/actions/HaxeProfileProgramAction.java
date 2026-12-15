package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.execution.profiler.icon.ExecutionProfilerIconGroup;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.DumbService;
import consulo.ui.ex.popup.JBPopupFactory;
import consulo.ui.ex.popup.PopupStep;
import consulo.ui.ex.popup.BaseListPopupStep;
import consulo.project.Project;
import consulo.localize.LocalizeValue;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowLaunches;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import com.intellij.plugins.haxe.profiler.HaxeProfilerExecutorSupport;
import com.intellij.plugins.haxe.profiler.HaxeProfilerExecutorSupport.ProfilerEntry;
import com.intellij.plugins.haxe.v2.toolwindow.HaxeToolWindowPanel;
import com.intellij.plugins.haxe.v2.runconfig.HaxeLaunchKind;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.ActionNode;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeToolWindowNodes.ProgramNode;
import consulo.execution.executor.Executor;
import org.jspecify.annotations.Nullable;

import consulo.ui.image.Image;

import java.util.List;

/**
 * Profile on the Build &amp; run tree row and on a launching action row whose
 * kind has a profiling lane: launches the build file's program through its
 * lane's IU profiler entry (compile attached as a
 * before-launch step, with the profiler's compile additions where the lane
 * needs them). One registered entry runs directly and names itself on the
 * action; several open a chooser; none — the profiler module missing, the
 * target without a lane, or every entry deleted in settings — hides it. A
 * configuration the profiler runner would refuse opens its editor instead
 * of launching (see {@link HaxeToolWindowLaunches#profileProgram}).
 */
public final class HaxeProfileProgramAction extends DumbAwareAction implements AnActionWithSyncUpdate {

  private final HaxeToolWindowPanel panel;

  public HaxeProfileProgramAction(HaxeToolWindowPanel panel) {
    super(HaxeBundle.messageValue("haxe.toolwindow.profile.action"), LocalizeValue.empty(), ExecutionProfilerIconGroup.profile());
    this.panel = panel;
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    Object selected = panel.getSelectedUserObject();
    if (project == null) return;
    List<ProfilerEntry> entries = profilerEntriesFor(selected);
    if (entries.isEmpty()) return; // raced a settings change - the action was disabled a moment ago
    if (entries.size() == 1) {
      profile(project, selected, entries.getFirst().executor());
      return;
    }
    BaseListPopupStep<ProfilerEntry> step =
      new BaseListPopupStep<>(HaxeBundle.message("haxe.toolwindow.profile.action"), entries) {
        @Override
        public String getTextFor(ProfilerEntry entry) {
          return entry.displayName();
        }

        @Override
        public Image getIconFor(ProfilerEntry entry) {
          return ExecutionProfilerIconGroup.profile();
        }

        @Override
        public @Nullable PopupStep<?> onChosen(ProfilerEntry entry, boolean finalChoice) {
          return doFinalStep(() -> profile(project, selected, entry.executor()));
        }
      };
    JBPopupFactory.getInstance()
      .createListPopup(step)
      .showInBestPositionFor(e.getDataContext());
  }

  @Override
  public void update(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    List<ProfilerEntry> entries = project != null ? profilerEntriesFor(panel.getSelectedUserObject()) : List.of();
    // no profiler runner accepts a configuration while the project indexes - Run/Debug gray out then too
    boolean indexing = project == null || DumbService.isDumb(project);
    e.getPresentation().setVisible(!entries.isEmpty());
    e.getPresentation().setEnabled(!entries.isEmpty() && !indexing);
    e.getPresentation().setText(entries.size() == 1
                                     ? HaxeBundle.messageValue("haxe.toolwindow.profile.action.with", entries.getFirst().displayName())
                                     : HaxeBundle.messageValue("haxe.toolwindow.profile.action"));
  }

  private static List<ProfilerEntry> profilerEntriesFor(@Nullable Object selected) {
    HaxeLaunchKind kind = HaxeRunProgramAction.launchKindOf(selected);
    HaxeProfilableRunConfiguration.Lane lane = kind == null ? null : kind.profilingLane();
    return lane == null ? List.of() : HaxeProfilerExecutorSupport.profilerExecutors(lane);
  }

  private static void profile(Project project, @Nullable Object selected, Executor executor) {
    switch (selected) {
      case ProgramNode programNode -> HaxeToolWindowLaunches.profileProgram(project, programNode, executor);
      case ActionNode actionNode when actionNode.launch() != null -> HaxeToolWindowLaunches.profileAction(project, actionNode, executor);
      case null, default -> { }
    }
  }

}
