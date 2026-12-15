package com.intellij.plugins.haxe.v2.toolwindow;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.console.ConsoleViewContentType;
import consulo.application.AllIcons;
import consulo.ui.ex.action.ActionManager;
import consulo.ui.ex.action.ActionToolbar;
import consulo.ui.ex.action.AnActionEvent;
import consulo.ui.ex.action.DefaultActionGroup;
import consulo.application.ApplicationManager;
import consulo.ui.ModalityState;
import consulo.ide.setting.ShowSettingsUtil;
import consulo.application.dumb.DumbAware;
import consulo.ui.ex.action.DumbAwareAction;
import consulo.project.Project;
import consulo.ui.ex.awt.SimpleToolWindowPanel;
import consulo.util.dataholder.Key;
import consulo.ui.ex.toolWindow.ToolWindow;
import consulo.project.ui.wm.ToolWindowFactory;
import consulo.project.ui.wm.ToolWindowManager;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildSettingsListener;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeCompilationServerListener;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeCompilationServerManager;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeDisplayProcessManager;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeServerAssignment;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeServerMetricsListener;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeServerProcesses;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeServerProcesses.ServerInfo;
import com.intellij.plugins.haxe.v2.buildtools.server.HaxeServerProcesses.ServerOutputListener;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildToolSettings;
import com.intellij.plugins.haxe.v2.buildtools.settings.ui.HaxeBuildToolsConfigurable;
import consulo.ui.ex.awt.JBSplitter;
import consulo.ui.ex.content.Content;
import consulo.ui.ex.content.ContentFactory;
import consulo.ui.ex.content.ContentManager;
import consulo.ui.ex.content.event.ContentManagerEvent;
import consulo.ui.ex.content.event.ContentManagerListener;
import consulo.application.util.concurrent.AppExecutorUtil;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JComponent;
import consulo.disposer.Disposer;
import consulo.annotation.component.ExtensionImpl;
import consulo.localize.LocalizeValue;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.toolWindow.ToolWindowAnchor;
import consulo.ui.image.Image;
import icons.HaxeIcons;

/**
 * Bottom tool window streaming the haxe compilation servers' stdio - startup
 * command, compile requests they serve, and any errors when clients connect.
 * Per-module SDKs mean several haxe versions can serve at once, so each server
 * instance gets its own tab (named after its SDK); tabs appear as instances
 * start and survive their server's restarts, replaying buffered history. The
 * dedicated display processes ({@link HaxeDisplayProcessManager}) get tabs
 * the same way.
 */
@ExtensionImpl
public final class HaxeServerConsoleWindowFactory implements ToolWindowFactory, DumbAware {

  /** The tool window id, as registered in plugin.xml. */
  public static final String TOOL_WINDOW_ID = "Haxe Compilation Server";

  private static final String TOOLBAR_PLACE = "HaxeServerConsoleToolbar";
  /** Marks a tab with the server-instance id it renders; absent on the placeholder tab. */
  private static final Key<String> SERVER_ID = Key.create("haxe.server.console.server.id");
  /** The manager owning the tab's process: the shared servers' or the display processes'. */
  private static final Key<HaxeServerProcesses> MANAGER = Key.create("haxe.server.console.manager");
  /** The tab's status half, refreshed when context health or server state changes. */
  private static final Key<HaxeServerStatusPanel> STATUS_PANEL = Key.create("haxe.server.console.status.panel");

  // Consulo: registration attributes from upstream plugin.xml
  @Override
  public String getId() {
    return TOOL_WINDOW_ID;
  }

  @Override
  public ToolWindowAnchor getAnchor() {
    return ToolWindowAnchor.BOTTOM;
  }

  @Override
  public Image getIcon() {
    return HaxeIcons.HAXE_LOGO_GRAY_13;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return LocalizeValue.localizeTODO(TOOL_WINDOW_ID);
  }

  @Override
  public boolean canCloseContents() {
    return true;
  }

  // Consulo: the message bus connections live as long as the window's content manager
  // (upstream: toolWindow.getDisposable())
  @RequiredUIAccess
  @Override
  public void createToolWindowContent(Project project, ToolWindow toolWindow) {
    project.getMessageBus()
      .connect(toolWindow.getContentManager())
      .subscribe(HaxeCompilationServerListener.class, () -> syncTabs(project, toolWindow));

    // context-health transitions arrive on background threads; the server
    // settings and a container's environment decide which server a context uses
    project.getMessageBus()
      .connect(toolWindow.getContentManager())
      .subscribe(HaxeBuildEventListener.class, HaxeBuildEventListener.Events.onAny(() -> updateStatusesLater(project, toolWindow)));
    project.getMessageBus()
      .connect(toolWindow.getContentManager())
      .subscribe(HaxeBuildSettingsListener.class, new HaxeBuildSettingsListener() {
        @Override
        public void compilerSettingsChanged() {
          updateStatusesLater(project, toolWindow);
        }

        @Override
        public void environmentChanged(String containerId, EnvironmentAspect aspect) {
          // the build command changes neither a container's server nor its failures
          if (aspect == EnvironmentAspect.COMPILE_COMMAND) return;
          updateStatusesLater(project, toolWindow);
        }
      });

    // the request counters move with every request; one refresh per interval keeps the EDT calm
    ThrottledRefresh statsRefresh = new ThrottledRefresh(() -> updateRequestStats(project, toolWindow));
    project.getMessageBus()
      .connect(toolWindow.getContentManager())
      .subscribe(HaxeServerMetricsListener.class, statsRefresh::request);

    // closing a tab means "done with that SDK's server": stop the process and
    // forget the instance (on project close the manager kills everything anyway,
    // so shutdown-time removals are harmless)
    toolWindow.getContentManager().addContentManagerListener(new ContentManagerListener() {
      @Override
      public void contentRemoved(ContentManagerEvent event) {
        String serverId = event.getContent().getUserData(SERVER_ID);
        HaxeServerProcesses manager = event.getContent().getUserData(MANAGER);
        if (serverId != null && manager != null) {
          manager.removeServer(serverId);
        }
      }
    });

    syncTabs(project, toolWindow);
  }

  /** Activates the console window and selects the server's tab (plain activation when the tab is absent). */
  public static void open(Project project, String serverId) {
    ToolWindow toolWindow = ToolWindowManager.getInstance(project).getToolWindow(TOOL_WINDOW_ID);
    if (toolWindow == null) return;
    toolWindow.activate(() -> {
      Content tab = findTab(toolWindow.getContentManager(), serverId);
      if (tab != null) {
        toolWindow.getContentManager().setSelectedContent(tab);
      }
    });
  }

  /** The shared compilation servers, then the dedicated display processes. */
  private static List<HaxeServerProcesses> managers(Project project) {
    return List.of(HaxeCompilationServerManager.getInstance(project), HaxeDisplayProcessManager.getInstance(project));
  }

  /** Mirrors the managers' instance lists into tabs; runs on the EDT (the topic delivers there). */
  private static void syncTabs(Project project, ToolWindow toolWindow) {
    ContentManager contentManager = toolWindow.getContentManager();
    boolean anyServer = false;
    for (HaxeServerProcesses manager : managers(project)) {
      for (ServerInfo info : manager.getServers()) {
        anyServer = true;
        removePlaceholder(contentManager);
        if (findTab(contentManager, info.id()) == null) {
          contentManager.addContent(createServerTab(project, manager, info));
        }
      }
    }
    if (!anyServer) {
      if (contentManager.getContentCount() == 0) {
        contentManager.addContent(createPlaceholderTab(project));
      }
      return;
    }
    updateStatuses(project, toolWindow);
  }

  private static void updateStatusesLater(Project project, ToolWindow toolWindow) {
    ApplicationManager.getApplication().invokeLater(() -> updateStatuses(project, toolWindow));
  }

  /** Refreshes every tab's status view and its red/green tab icon. */
  private static void updateStatuses(Project project, ToolWindow toolWindow) {
    if (project.isDisposed()) return;
    for (Content content : toolWindow.getContentManager().getContents()) {
      String serverId = content.getUserData(SERVER_ID);
      HaxeServerProcesses manager = content.getUserData(MANAGER);
      HaxeServerStatusPanel status = content.getUserData(STATUS_PANEL);
      if (serverId == null || manager == null || status == null) continue;
      boolean running = manager.isRunning(serverId);
      if (!running) {
        status.clearFetchedStats();
      }
      status.update(project, manager, serverId);
      content.setIcon(statusIcon(status.hasFailures(), running));
    }
  }

  /** Refreshes only the request counters of every tab. */
  private static void updateRequestStats(Project project, ToolWindow toolWindow) {
    if (project.isDisposed() || toolWindow.isDisposed()) return;
    for (Content content : toolWindow.getContentManager().getContents()) {
      HaxeServerStatusPanel status = content.getUserData(STATUS_PANEL);
      if (status != null) {
        status.updateRequestStats();
      }
    }
  }

  @Nullable
  private static Image statusIcon(boolean hasFailures, boolean running) {
    if (hasFailures) return AllIcons.General.Error;
    return running ? AllIcons.General.InspectionsOK : null;
  }

  @Nullable
  private static Content findTab(ContentManager contentManager, String serverId) {
    for (Content content : contentManager.getContents()) {
      if (serverId.equals(content.getUserData(SERVER_ID))) {
        return content;
      }
    }
    return null;
  }

  private static void removePlaceholder(ContentManager contentManager) {
    for (Content content : contentManager.getContents()) {
      if (content.getUserData(SERVER_ID) == null) {
        contentManager.removeContent(content, true);
      }
    }
  }

  private static Content createServerTab(Project project, HaxeServerProcesses manager, ServerInfo info) {
    ConsoleView console = TextConsoleBuilderFactory.getInstance()
      .createBuilder(project)
      .getConsole();
    ServerOutputListener listener =
      (text, outputType) -> console.print(text, ConsoleViewContentType.getConsoleViewType(outputType));
    manager.addOutputListener(info.id(), listener);

    ActionLabels labels = ActionLabels.of(manager);
    DefaultActionGroup toolbarGroup = new DefaultActionGroup();
    toolbarGroup.add(new StartTabServerAction(project, manager, info.id(), labels, false));
    toolbarGroup.add(new StartTabServerAction(project, manager, info.id(), labels, true));
    toolbarGroup.add(new StopTabServerAction(manager, info.id(), labels));

    // console left, status view right - failures need selectable text, not tooltips
    HaxeServerStatusPanel status = new HaxeServerStatusPanel();
    JBSplitter splitter = new JBSplitter(false, 0.7f);
    splitter.setFirstComponent(console.getComponent());
    splitter.setSecondComponent(status);

    Content content = ContentFactory.getInstance()
      .createContent(wrapWithToolbar(splitter, toolbarGroup), info.displayName(), false);
    content.putUserData(SERVER_ID, info.id());
    content.putUserData(MANAGER, manager);
    content.putUserData(STATUS_PANEL, status);
    content.setCloseable(true);
    content.setDisposer(() -> {
      manager.removeOutputListener(info.id(), listener);
      Disposer.dispose(console);
    });
    return content;
  }

  /** Shown until the first server instance exists; offers starting the default SDK's server. */
  private static Content createPlaceholderTab(Project project) {
    ConsoleView console = TextConsoleBuilderFactory.getInstance()
      .createBuilder(project)
      .getConsole();
    boolean enabled = HaxeBuildToolSettings.getInstance(project).isCompilationServerEnabled();
    String hint = enabled ? HaxeBundle.message("haxe.server.console.hint.stopped")
                          : HaxeBundle.message("haxe.server.console.hint.disabled");
    console.print(hint + "\n", ConsoleViewContentType.SYSTEM_OUTPUT);

    DefaultActionGroup toolbarGroup = new DefaultActionGroup();
    toolbarGroup.add(new StartDefaultServerAction(project));
    Content content = ContentFactory.getInstance()
      .createContent(wrapWithToolbar(console.getComponent(), toolbarGroup), "", false);
    content.setCloseable(false);
    content.setDisposer(() -> Disposer.dispose(console));
    return content;
  }

  private static SimpleToolWindowPanel wrapWithToolbar(JComponent component, DefaultActionGroup group) {
    SimpleToolWindowPanel panel = new SimpleToolWindowPanel(false, true);
    ActionToolbar toolbar = ActionManager.getInstance().createActionToolbar(TOOLBAR_PLACE, group, false);
    toolbar.setTargetComponent(panel);
    panel.setToolbar(toolbar.getComponent());
    panel.setContent(component);
    return panel;
  }

  /** Turns a burst of change notifications from any thread into one EDT refresh per {@value #DELAY_MS} ms. */
  private static final class ThrottledRefresh {
    private static final int DELAY_MS = 300;

    private final Runnable refresh;
    private final AtomicBoolean scheduled = new AtomicBoolean();

    ThrottledRefresh(Runnable refresh) {
      this.refresh = refresh;
    }

    void request() {
      if (!scheduled.compareAndSet(false, true)) return;
      AppExecutorUtil.getAppScheduledExecutorService().schedule(this::refreshOnEdt, DELAY_MS, TimeUnit.MILLISECONDS);
    }

    private void refreshOnEdt() {
      // a plain label update, so any modality will do
      ApplicationManager.getApplication().invokeLater(() -> {
        scheduled.set(false);
        refresh.run();
      }, ModalityState.any());
    }
  }

  private static final class StartDefaultServerAction extends DumbAwareAction implements AnActionWithSyncUpdate {
    private final Project project;

    StartDefaultServerAction(Project project) {
      super(HaxeBundle.message("haxe.server.console.start"), null, AllIcons.Actions.Execute);
      this.project = project;
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
      // ensureRunning is a no-op returning -1 while the server is disabled in settings
      if (!HaxeBuildToolSettings.getInstance(project).isCompilationServerEnabled()) {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, HaxeBuildToolsConfigurable.class);
        return;
      }
      if (!HaxeProjectTrust.confirmForAction(project, HaxeBundle.message("haxe.trust.action.server.start"))) {
        return;
      }
      // process creation must stay off the EDT
      AppExecutorUtil.getAppExecutorService()
        .execute(() -> HaxeCompilationServerManager.getInstance(project).ensureRunning(HaxeServerAssignment.shared(project, null)));
    }

    @Override
    public void update(AnActionEvent e) {
      e.getPresentation().setEnabled(!HaxeCompilationServerManager.getInstance(project).isAnyRunning());
    }

  }

  /** The toolbar texts of a tab, by the kind of process it shows. */
  private record ActionLabels(String start, String restart, String stop) {
    static ActionLabels of(HaxeServerProcesses manager) {
      if (manager instanceof HaxeDisplayProcessManager) {
        return new ActionLabels(HaxeBundle.message("haxe.server.console.display.start"),
                                HaxeBundle.message("haxe.server.console.display.restart"),
                                HaxeBundle.message("haxe.server.console.display.stop"));
      }
      return new ActionLabels(HaxeBundle.message("haxe.server.console.start"),
                              HaxeBundle.message("haxe.server.console.restart"),
                              HaxeBundle.message("haxe.server.console.stop"));
    }
  }

  /**
   * Start (enabled while the process is stopped) and Restart (while it runs):
   * restartServer on a dead entry is a plain start.
   */
  private static final class StartTabServerAction extends DumbAwareAction implements AnActionWithSyncUpdate {
    private final Project project;
    private final HaxeServerProcesses manager;
    private final String serverId;
    private final boolean restart;

    StartTabServerAction(Project project, HaxeServerProcesses manager, String serverId,
                         ActionLabels labels, boolean restart) {
      super(restart ? labels.restart() : labels.start(), null, restart ? AllIcons.Actions.Restart : AllIcons.Actions.Execute);
      this.project = project;
      this.manager = manager;
      this.serverId = serverId;
      this.restart = restart;
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
      if (!HaxeProjectTrust.confirmForAction(project, HaxeBundle.message("haxe.trust.action.server.start"))) {
        return;
      }
      // process creation must stay off the EDT
      AppExecutorUtil.getAppExecutorService().execute(() -> manager.restartServer(serverId));
    }

    @Override
    public void update(AnActionEvent e) {
      e.getPresentation().setEnabled(manager.isRunning(serverId) == restart);
    }

  }

  private static final class StopTabServerAction extends DumbAwareAction implements AnActionWithSyncUpdate {
    private final HaxeServerProcesses manager;
    private final String serverId;

    StopTabServerAction(HaxeServerProcesses manager, String serverId, ActionLabels labels) {
      super(labels.stop(), null, AllIcons.Actions.Suspend);
      this.manager = manager;
      this.serverId = serverId;
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
      manager.stopServer(serverId);
    }

    @Override
    public void update(AnActionEvent e) {
      e.getPresentation().setEnabled(manager.isRunning(serverId));
    }

  }
}
