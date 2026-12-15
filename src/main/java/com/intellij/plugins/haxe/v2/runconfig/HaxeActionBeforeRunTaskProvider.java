package com.intellij.plugins.haxe.v2.runconfig;

import consulo.module.Module;
import consulo.execution.configuration.ModuleBasedConfiguration;
import consulo.haxe.module.extension.HaxeModuleExtension;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions;
import com.intellij.plugins.haxe.config.HaxeTarget;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.testing.run.HaxeTestRunConfiguration;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe.HxcppVshaxeRunConfiguration;
import com.dslplatform.json.CompiledJson;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileType;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildClasspaths;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildSystem;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCommandNotifications;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCompileCommands;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions.Debugger;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolCommandLines;
import com.intellij.plugins.haxe.v2.buildtools.HaxeUnsavedDocuments;
import com.intellij.plugins.haxe.v2.buildtools.HxcppExecutables;
import com.intellij.plugins.haxe.v2.buildtools.HxmlProjects;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxelibInstaller;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxelibMutations;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.build.ui.BuildViewManager;
import consulo.build.ui.DefaultBuildDescriptor;
import consulo.build.ui.process.BuildProcessHandler;
import consulo.build.ui.progress.BuildProgress;
import consulo.build.ui.progress.BuildProgressDescriptor;
import consulo.dataContext.DataContext;
import consulo.disposer.Disposable;
import consulo.execution.BeforeRunFragment;
import consulo.execution.BeforeRunTask;
import consulo.execution.RunManager;
import consulo.execution.configuration.RunConfiguration;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.executor.Executor;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.localize.LocalizeValue;
import consulo.process.ExecutionException;
import consulo.process.KillableProcessHandler;
import consulo.process.ProcessConsoleType;
import consulo.process.ProcessHandler;
import consulo.process.ProcessHandlerBuilderFactory;
import consulo.process.ProcessOutputType;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.project.Project;
import consulo.project.ui.notification.NotificationAction;
import consulo.project.ui.notification.NotificationType;
import consulo.ui.UIAccess;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.action.AnAction;
import consulo.ui.image.Image;
import consulo.util.dataholder.Key;
import consulo.util.dataholder.UserDataHolder;
import consulo.util.io.PathUtil;
import consulo.util.lang.StringUtil;
import consulo.util.xml.serializer.annotation.Attribute;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;

/**
 * Before-launch step that runs a Haxe action (a build file's compile/build command).
 * Under the Debug executor the target's debug additions (e.g. {@code -debug}) for
 * the launched configuration's debugger are appended automatically, so one visible
 * configuration compiles a normal build on Run and a debuggable build on Debug.
 * <p>
 * Consulo: a {@link BeforeRunFragment} - the task is a serialized state bean, its
 * settings are edited by {@link HaxeActionBeforeRunEditor} in the platform's dialog.
 */
@ExtensionImpl
public final class HaxeActionBeforeRunTaskProvider implements BeforeRunFragment<HaxeActionBeforeRunTaskProvider.Task> {

  public static final String ID = "HaxeActionBeforeRun";
  /** The compile command the step last ran for a configuration: {@code ${executable}} reads the launch's debug flags and defines from it. */
  private static final Key<List<String>> LAST_COMPILE = Key.create("haxe.build.step.last.compile");

  /** Serialized as attributes of the task element: the property names are the stored keys. */
  @CompiledJson
  public static final class Task extends BeforeRunTask {
    private String buildFile = "";
    private String action = HxmlProjects.BUILD_ACTION;
    private String arguments = "";
    // opt-out for projects whose build files already carry the debug flags/lib
    private boolean injectDebugArguments = true;
    // test compiles set this: a multi-section hxml compiles only its selected
    // --next section, so the extra arguments reach that section (they would
    // otherwise land in the LAST one - haxe's trailing-argument rule)
    private boolean sectionScoped;

    public Task() {
    }

    @Attribute("buildFile")
    public String getBuildFilePath() {
      return StringUtil.notNullize(buildFile);
    }

    @Attribute("action")
    public String getActionName() {
      return StringUtil.notNullize(action, HxmlProjects.BUILD_ACTION);
    }

    @Attribute("arguments")
    public String getExtraArguments() {
      return StringUtil.notNullize(arguments);
    }

    @Attribute("injectDebugArguments")
    public boolean isInjectDebugArguments() {
      return injectDebugArguments;
    }

    @Attribute("sectionScoped")
    public boolean isSectionScoped() {
      return sectionScoped;
    }

    public void setBuildFilePath(@Nullable String path) {
      buildFile = StringUtil.notNullize(path);
    }

    public void setActionName(@Nullable String name) {
      action = StringUtil.notNullize(name);
    }

    public void setExtraArguments(@Nullable String arguments) {
      this.arguments = StringUtil.notNullize(arguments);
    }

    public void setInjectDebugArguments(boolean inject) {
      injectDebugArguments = inject;
    }

    public void setSectionScoped(boolean scoped) {
      sectionScoped = scoped;
    }
  }

  @Override
  public String getId() {
    return ID;
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("haxe.before.run.name");
  }

  @Override
  public @Nullable Image getIcon(RunConfiguration configuration) {
    return HaxeIcons.HAXE_LOGO;
  }

  @Override
  public LocalizeValue getDescription(Task task) {
    if (task.getBuildFilePath().isEmpty()) {
      return HaxeDebuggerBundle.messageValue("haxe.before.run.name");
    }
    return HaxeDebuggerBundle.messageValue("haxe.before.run.description",
                                           task.getActionName(), PathUtil.getFileName(task.getBuildFilePath()));
  }

  @Override
  public Class<Task> getStateClass() {
    return Task.class;
  }

  @Override
  public boolean isConfigurable() {
    return true;
  }

  @Override
  public @Nullable Task createTask(RunConfiguration configuration) {
    return new Task();
  }

  // Consulo: the platform hosts the editor in its own dialog (upstream's configureTask
  // showed HaxeActionBeforeRunDialog)
  // a test configuration's step is derived from its tests file and filter: the editor shows it read-only
  @RequiredUIAccess
  @Override
  public RunConfigurationFragmentEditor<Task> createEditor(RunConfiguration configuration, Disposable parent) {
    return new HaxeActionBeforeRunEditor(configuration, debuggerOf(configuration), parent);
  }

  // Consulo: the platform calls this on a pooled thread, so the compile runs
  // blocking here, as upstream's executeTask did; a failure cancels the launch
  @Override
  public CompletableFuture<?> executeAsync(UIAccess uiAccess,
                                           DataContext context,
                                           RunConfiguration configuration,
                                           ExecutionEnvironment environment,
                                           Task task) {
    return executeTask(configuration, environment, task)
           ? CompletableFuture.completedFuture(null)
           : CompletableFuture.failedFuture(new CancellationException());
  }

  private boolean executeTask(RunConfiguration configuration,
                              ExecutionEnvironment environment,
                              Task task) {
    Project project = configuration.getProject();
    // the platform does not block run configurations in an untrusted project;
    // the action, test and interp configurations ask in getState, and this
    // covers a Haxe step on any other configuration - no dialog off the EDT
    if (!HaxeProjectTrust.isTrusted(project)) {
      String message = HaxeDebuggerBundle.message("haxe.before.run.untrusted");
      HaxeCommandNotifications.notify(project, getName().get(), message, NotificationType.ERROR);
      return false;
    }

    HaxeUnsavedDocuments.saveAll();
    // test compiles derive their arguments at LAUNCH - the task's stored
    // snapshot goes stale when the framework/reporter wiring evolves. An
    // hxml single-run (gutter) compile arrives fully formed: its generated
    // main replaces the build's own, so the action-plus-file resolution and
    // the section scoping must not touch it.
    boolean templateCompile = configuration instanceof HaxeTestRunConfiguration testConfiguration
                              && testConfiguration.compilesThroughTemplate();
    if (!templateCompile && !runBeforeActions(project, task)) return false;
    HaxeCompileCommands.@Nullable Resolved resolved = resolveCompile(project, configuration, task, templateCompile);
    if (resolved == null) return false;
    // a chain-only action did its work in the actions it runs first
    if (resolved.chainOnly()) return true;

    List<String> command = compileCommand(project, configuration, environment.getExecutor(), task, templateCompile, resolved);
    if (command == null) return false;
    if (configuration instanceof UserDataHolder holder) {
      holder.putUserData(LAST_COMPILE, command);
    }

    LocalizeValue title = HaxeDebuggerBundle.messageValue("haxe.before.run.build.title",
                                                          task.getActionName(), PathUtil.getFileName(task.getBuildFilePath()));
    String workDirectory = StringUtil.notNullize(resolved.workDirectory(), StringUtil.notNullize(project.getBasePath()));
    return runInBuildView(project, resolved.containerId(), command, workDirectory, title);
  }

  /** Runs the actions the task's action runs before itself, each in the Build tool window; false at the first failure or an unusable chain (notified). */
  private static boolean runBeforeActions(Project project, Task task) {
    String buildFilePath = task.getBuildFilePath();
    String actionName = task.getActionName();
    HaxeCompileCommands.RunBefore runBefore =
      HaxeReadActions.compute(() -> HaxeCompileCommands.resolveRunBefore(project, buildFilePath, actionName));
    if (runBefore.problem() != null) {
      notifyFailure(project, runBefore.problem());
      return false;
    }
    String fileName = PathUtil.getFileName(buildFilePath);
    for (HaxeCompileCommands.NamedAction action : runBefore.actions()) {
      HaxeCompileCommands.Resolved resolved = action.resolved();
      List<String> command =
        HaxeCompileCommands.connectIfEnabled(project, resolved.containerId(), resolved.connectEligible(), resolved.command());
      String workDirectory = StringUtil.notNullize(resolved.workDirectory(), StringUtil.notNullize(project.getBasePath()));
      LocalizeValue title = HaxeDebuggerBundle.messageValue("haxe.before.run.build.title", action.name(), fileName);
      if (!runInBuildView(project, resolved.containerId(), command, workDirectory, title)) return false;
    }
    return true;
  }

  /** The compile to run, or null when it does not resolve (the user was notified). */
  private static HaxeCompileCommands.@Nullable Resolved resolveCompile(Project project,
                                                                     RunConfiguration configuration,
                                                                     Task task,
                                                                     boolean templateCompile) {
    HaxeCompileCommands.@Nullable Resolved resolved;
    if (templateCompile) {
      resolved = ((HaxeTestRunConfiguration)configuration).resolveSingleRunCompile();
    }
    else {
      String extraArguments = configuration instanceof HaxeTestRunConfiguration testConfiguration
                              ? testConfiguration.currentCompileArguments()
                              : task.getExtraArguments();
      if (extraArguments == null) {
        String buildFileName = PathUtil.getFileName(task.getBuildFilePath());
        notifyFailure(project, HaxeBundle.message("haxe.test.single.unresolvable", buildFileName));
        return null;
      }
      String buildFilePath = task.getBuildFilePath();
      String actionName = task.getActionName();
      resolved = HaxeReadActions.compute(() -> HaxeCompileCommands.resolveAction(project, buildFilePath, actionName, extraArguments));
    }
    if (resolved == null) {
      notifyFailure(project, HaxeDebuggerBundle.message("haxe.before.run.unresolvable", task.getBuildFilePath()));
    }
    return resolved;
  }

  /**
   * The resolved command plus the launch's debug additions, connected to the
   * compilation server when enabled; null when the debug build lacks its
   * server lib (the user was notified).
   */
  @Nullable
  private static List<String> compileCommand(Project project,
                                             RunConfiguration configuration,
                                             Executor executor,
                                             Task task,
                                             boolean templateCompile,
                                             HaxeCompileCommands.Resolved resolved) {
    List<String> command = new ArrayList<>(baseCommand(project, task, templateCompile, resolved));
    boolean debug = DefaultDebugExecutor.EXECUTOR_ID.equals(executor.getId());
    if (debug && task.isInjectDebugArguments()) {
      Debugger debugger = debuggerOf(configuration);
      // a single-run compile is a DIRECT haxe compile whatever the build
      // system, so its additions use the haxe spelling - the tool spellings
      // (lime's --haxelib=) are unknown options to haxe itself
      List<String> additions = templateCompile
                               ? singleRunDebugAdditions(project, task.getBuildFilePath(), debugger)
                               : debugAdditions(project, task.getBuildFilePath(), debugger);
      if (additions != null) {
        if (!ensureHxcppDebugServerInstalled(project, additions, debugger)) return null;
        command.addAll(additions);
      }
    }
    List<String> moduleDefines = moduleDefineArguments(project, configuration, task);
    if (!moduleDefines.isEmpty()) {
      command.addAll(moduleDefines);
    }
    List<String> profilingAdditions = profilingAdditions(project, configuration, executor, task);
    if (profilingAdditions != null) {
      command.addAll(profilingAdditions);
    }
    return HaxeCompileCommands.connectIfEnabled(project, resolved.containerId(), resolved.connectEligible(), command);
  }

  /**
   * Consulo: the defines of the configuration's module (its Haxe module extension),
   * in the build system's spelling - the editor's #if evaluation uses them too.
   */
  private static List<String> moduleDefineArguments(Project project, RunConfiguration configuration, Task task) {
    Module module = configuration instanceof ModuleBasedConfiguration<?> moduleBased ? moduleBased.getConfigurationModule().getModule() : null;
    List<String> plain = HaxeModuleExtension.defineArgumentsOf(module);
    if (plain.isEmpty()) return plain;
    HaxeBuildFile buildFile = HaxeReadActions.compute(() -> HaxeBuildFileScanner.findBuildFile(project, task.getBuildFilePath()));
    return buildFile == null ? plain : HaxeBuildSystem.of(buildFile.type()).forwardedArguments(plain);
  }

  /**
   * Runs the compile with its output streamed into the Build tool window
   * (activated on start) - it runs before the launch, and without visible
   * output a native build's minutes of compilation look like a hang.
   */
  private static boolean runInBuildView(Project project,
                                        String containerId,
                                        List<String> command,
                                        String workDirectory,
                                        LocalizeValue title) {
    KillableProcessHandler handler;
    try {
      GeneralCommandLine commandLine = HaxeToolCommandLines.interactive(project, containerId, command, workDirectory);
      // Consulo: the PTY upstream's PtyCommandLine gave comes from the handler's console type
      ProcessHandler processHandler = Application.get().getInstance(ProcessHandlerBuilderFactory.class)
        .newBuilder(commandLine)
        .consoleType(ProcessConsoleType.EXTERNAL_EMULATION)
        .colored()
        .killable()
        .build();
      handler = (KillableProcessHandler)processHandler;
    }
    catch (ExecutionException e) {
      notifyFailure(project, StringUtil.notNullize(e.getMessage()));
      return false;
    }

    BuildProgress<BuildProgressDescriptor> progress = BuildViewManager.getInstance(project).createBuildProgress();
    // the root progress takes its id FROM the descriptor - progress.getId()
    // asserts before start(), so the build id must be our own object
    DefaultBuildDescriptor buildDescriptor =
      new DefaultBuildDescriptor(new Object(), title, workDirectory, System.currentTimeMillis());
    buildDescriptor.setActivateToolWindowWhenAdded(true);
    // surfacing the compile as the build's process handler enables the Build
    // view's Stop action - the escape hatch when a compile hangs (e.g. on a
    // wedged compilation server connection), hence the hard kill below
    buildDescriptor.withProcessHandler(new CompileProcessHandler(handler, title.get()), null);
    progress.start(BuildProgressDescriptor.of(buildDescriptor));

    // the process handler announces the command line as its first output -
    // printing it manually doubles the line
    handler.addProcessListener(new ProcessListener() {
      @Override
      public void onTextAvailable(ProcessEvent event, Key outputType) {
        // Consulo: the build progress takes a stdout/stderr flag instead of the output type
        progress.output(event.getText(), !ProcessOutputType.isStderr(outputType));
      }
    });
    handler.startNotify();
    // a cancelled wait (the launch's progress cancelled) must not leave the compiler running
    if (!handler.waitFor()) {
      handler.killProcess();
    }
    int exitCode = Objects.requireNonNullElse(handler.getExitCode(), -1);
    if (exitCode != 0) {
      LocalizeValue failure = HaxeDebuggerBundle.messageValue("haxe.before.run.failed", String.valueOf(exitCode));
      progress.fail(System.currentTimeMillis(), failure);
      return false;
    }
    progress.finish();
    return true;
  }

  /** Adapts the compiler process to the Build view: its Stop action kills the underlying process outright. */
  private static final class CompileProcessHandler extends BuildProcessHandler {
    private final KillableProcessHandler delegate;
    private final String executionName;

    CompileProcessHandler(KillableProcessHandler delegate, String executionName) {
      this.delegate = delegate;
      this.executionName = executionName;
      delegate.addProcessListener(new ProcessListener() {
        @Override
        public void processTerminated(ProcessEvent event) {
          notifyProcessTerminated(event.getExitCode());
        }
      });
    }

    @Override
    public String getExecutionName() {
      return executionName;
    }

    @Override
    protected void destroyProcessImpl() {
      delegate.killProcess();
    }

    @Override
    protected void detachProcessImpl() {
      delegate.detachProcess();
      notifyProcessDetached();
    }

    @Override
    public boolean detachIsDefault() {
      return false;
    }

    /** Console input reaches the compiler's stdin, so prompts can be answered. */
    @Override
    public @Nullable OutputStream getProcessInput() {
      return delegate.getProcessInput();
    }
  }

  /** The compile command; a section-scoped suite run narrows it to the selected section. */
  private static List<String> baseCommand(Project project,
                                          Task task,
                                          boolean templateCompile,
                                          HaxeCompileCommands.Resolved resolved) {
    if (templateCompile || !task.isSectionScoped()) return resolved.command();
    return HaxeReadActions.compute(() -> sectionScopedCommand(project, task.getBuildFilePath(), resolved.command()));
  }

  /** The resolved command scoped to the hxml's selected {@code --next} section; unchanged for non-hxml files. */
  private static List<String> sectionScopedCommand(Project project,
                                                   String buildFilePath,
                                                   List<String> command) {
    HaxeBuildFile buildFile = HaxeBuildFileScanner.findBuildFile(project, buildFilePath);
    if (buildFile == null || buildFile.type() != HaxeBuildFileType.HXML) return command;
    return HxmlProjects.scopeToSelectedSection(project, buildFile.file(), command);
  }

  /**
   * The build's classpath roots from the configuration's Haxe build step, or
   * empty without one — debug runners scope breakpoint binding and frame
   * resolution with them (the configuration itself only knows the artifact).
   */
  public static List<String> buildStepSourceDirectories(RunConfiguration configuration) {
    String buildFilePath = buildStepFilePath(configuration);
    if (buildFilePath == null) return List.of();
    return HaxeReadActions.compute(
      () -> HaxeBuildClasspaths.sourceDirectories(configuration.getProject(), buildFilePath));
  }

  /** The build file of the configuration's Haxe build step, or null without one. */
  @Nullable
  public static String buildStepFilePath(RunConfiguration configuration) {
    // Consulo: the run manager holds a configuration's before-launch tasks
    return RunManager.getInstance(configuration.getProject()).getBeforeRunTasks(configuration, Task.class).stream()
      .map(Task::getBuildFilePath)
      .filter(path -> !path.isBlank())
      .findFirst()
      .orElse(null);
  }

  /**
   * The executable the configuration's Haxe build step writes for the current
   * launch, which {@code ${executable}} stands for: an hxml C++ build's
   * {@code -cpp} folder and hxcpp's name for the result, the debug flags and
   * defines of the step's last compile counted in. Null without a build step,
   * or for a build that links no executable this machine runs.
   */
  @Nullable
  public static Path builtExecutable(RunConfiguration configuration) {
    String path = buildStepFilePath(configuration);
    if (path == null) return null;
    Project project = configuration.getProject();
    HaxeBuildFile buildFile = HaxeReadActions.compute(() -> HaxeBuildFileScanner.findBuildFile(project, path));
    if (buildFile == null) return null;
    List<String> lastCompile = configuration instanceof UserDataHolder holder ? holder.getUserData(LAST_COMPILE) : null;
    return HxcppExecutables.executable(project, buildFile, lastCompile != null ? lastCompile : List.of());
  }

  /**
   * The compile additions a PROFILING launch injects — the hxcpp telemetry
   * entry's defines plus its start/stop bootstrap, the tracy entry's plain
   * defines, the flash entry's telemetry opt-in, or the browser entry's
   * source-map emission — in the build system's tool spelling; null on every
   * non-profiling launch.
   */
  @Nullable
  private static List<String> profilingAdditions(Project project,
                                                 RunConfiguration configuration,
                                                 Executor executor,
                                                 Task task) {
    HaxeBuildFile buildFile = HaxeReadActions.compute(() -> HaxeBuildFileScanner.findBuildFile(project, task.getBuildFilePath()));
    if (buildFile == null) return null;
    List<String> plain = plainProfilingAdditions(configuration, executor);
    return plain == null ? null : HaxeBuildSystem.of(buildFile.type()).forwardedArguments(plain);
  }

  /** The profiler's additions in plain haxe spelling; null when the executor is no profiler of the configuration's lane. */
  @Nullable
  private static List<String> plainProfilingAdditions(RunConfiguration configuration, Executor executor) {
    if (configuration instanceof com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij.HxcppIntellijRunConfiguration hxcpp) {
      Path dumpPath = hxcpp.expectedDumpPath();
      if (dumpPath == null) return null;
      List<String> telemetry = com.intellij.plugins.haxe.profiler.HaxeProfilerExecutorSupport.hxcppProfilingAdditions(executor, dumpPath);
      return telemetry != null ? telemetry : com.intellij.plugins.haxe.profiler.HaxeProfilerExecutorSupport.hxcppTracyAdditions(executor);
    }
    if (configuration instanceof com.intellij.plugins.haxe.runner.debugger.hashlink.HashLinkRunConfiguration) {
      return com.intellij.plugins.haxe.profiler.HaxeProfilerExecutorSupport.hlProfilingAdditions(executor);
    }
    // Consulo: TODO the browser configuration's js additions - BrowserRunConfiguration is not ported yet
    return null;
  }

  /**
   * The debugger the configuration attaches on Debug - it picks the hxcpp
   * server lib and the Flash debugger tag of the debug build. Everything
   * without a dedicated debugger (HashLink, browser, AIR, HXCPP (IntelliJ),
   * tests) takes the default additions.
   */
  static Debugger debuggerOf(RunConfiguration configuration) {
    if (configuration instanceof HxcppVshaxeRunConfiguration) return Debugger.HXCPP_VSHAXE;
    // Consulo: TODO legacy HXCPP -> HXCPP_LEGACY and Flash Player -> FLASH_PLAYER - those configurations are not ported yet
    return Debugger.DEFAULT;
  }

  /** The build system's debug compile additions for the file's current selection and the debugger, or null when it has none. */
  @Nullable
  static List<String> debugAdditions(Project project, String buildFilePath, Debugger debugger) {
    HaxeBuildFile buildFile = HaxeReadActions.compute(() -> HaxeBuildFileScanner.findBuildFile(project, buildFilePath));
    if (buildFile == null) return null;
    return HaxeReadActions.compute(
      () -> HaxeBuildSystem.of(buildFile.type()).debugCompileAdditions(project, buildFile, debugger));
  }

  /** Debug additions for a single-run compile: always the plain haxe spelling for the selected target (see the call site). */
  @Nullable
  private static List<String> singleRunDebugAdditions(Project project,
                                                      String buildFilePath,
                                                      Debugger debugger) {
    HaxeBuildFile buildFile = HaxeReadActions.compute(() -> HaxeBuildFileScanner.findBuildFile(project, buildFilePath));
    if (buildFile == null) return null;
    return HaxeReadActions.compute(() -> {
      HaxeTarget target = HaxeBuildSystem.of(buildFile.type()).launchTarget(project, buildFile);
      return target != null ? HaxeDebugAdditions.forTarget(target, debugger) : null;
    });
  }

  /**
   * A debug compile pulling in the debugger's hxcpp server haxelib dies with
   * a raw haxelib error in the build console when the lib is absent. Checked
   * up front instead, turning the failure into a notification whose Install
   * action fetches the lib (published on lib.haxe.org). True when the
   * additions need no server lib or it is already present.
   */
  private static boolean ensureHxcppDebugServerInstalled(Project project,
                                                         List<String> additions,
                                                         Debugger debugger) {
    String serverLib = debugger.hxcppServerLib();
    if (serverLib == null) return true;
    // covers every spelling: haxe's "-lib X", lime's "--haxelib=X", nme's "--library X"
    boolean needsServerLib = additions.stream().anyMatch(addition -> addition.contains(serverLib));
    if (!needsServerLib) return true;
    if (HaxelibInstaller.isInstalled(project, serverLib)) return true;

    String title = HaxeDebuggerBundle.message("haxe.before.run.name");
    String message = HaxeDebuggerBundle.message("haxe.before.run.debug.server.missing", serverLib);
    AnAction installAction = installDebugServerAction(project, serverLib);
    HaxeCommandNotifications.notify(project, title, message, NotificationType.ERROR, installAction);
    return false;
  }

  private static AnAction installDebugServerAction(Project project, String serverLib) {
    LocalizeValue text = HaxeDebuggerBundle.messageValue("haxe.before.run.debug.server.install");
    return NotificationAction.createExpiring(text, (event, notification) -> installDebugServerInBackground(project, serverLib));
  }

  private static void installDebugServerInBackground(Project project, String serverLib) {
    String progressTitle = HaxeDebuggerBundle.message("haxe.before.run.debug.server.installing", serverLib);
    String failureTitle = HaxeDebuggerBundle.message("haxe.before.run.debug.server.install.failed", serverLib);
    HaxelibMutations.Mutation install = indicator -> HaxelibInstaller.install(project, serverLib, null, null);
    HaxelibMutations.queue(project, progressTitle, failureTitle, install, () -> notifyDebugServerInstalled(project, serverLib));
  }

  private static void notifyDebugServerInstalled(Project project, String serverLib) {
    String message = HaxeDebuggerBundle.message("haxe.before.run.debug.server.installed", serverLib);
    HaxeCommandNotifications.notify(project, message, NotificationType.INFORMATION);
  }

  private static void notifyFailure(Project project, String message) {
    String title = HaxeDebuggerBundle.message("haxe.before.run.name");
    HaxeCommandNotifications.notify(project, title, message, NotificationType.ERROR);
  }
}
