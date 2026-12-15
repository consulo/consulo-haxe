package com.intellij.plugins.haxe.v2.testing.run;

import consulo.execution.BeforeRunTask;
import consulo.execution.executor.Executor;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.executor.DefaultRunExecutor;
import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import consulo.execution.ExecutionUtil;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildClasspaths;
import consulo.application.util.concurrent.AppExecutorUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The single dispatch every unit-test entry point (tool window tree, container
 * context actions, gutter markers) converges on: find or create
 * the tests build file's run configuration, update its suite/test selection, and launch it
 * through the run-configuration machinery so it lands in the dropdown and can
 * be rerun from the main UI.
 */
public final class HaxeTestRunConfigurations {

  private HaxeTestRunConfigurations() {
  }

  private static RunnerAndConfigurationSettings findOrCreate(Project project,
                                                             String buildFilePath,
                                                             @Nullable String testClass,
                                                             @Nullable String testMethod) {
    RunManager runManager = RunManager.getInstance(project);
    String wantedClass = StringUtil.notNullize(testClass);
    String wantedMethod = StringUtil.notNullize(testMethod);
    RunnerAndConfigurationSettings settings = runManager.getAllSettings().stream()
      .filter(candidate -> runsSelection(candidate, buildFilePath, wantedClass, wantedMethod))
      .findFirst()
      .orElse(null);

    boolean created = settings == null;
    if (created) {
      HaxeTestConfigurationFactory factory = HaxeTestRunConfigurationType.getInstance().getFactory();
      settings = runManager.createRunConfiguration("haxe-tests", factory);
    }
    HaxeTestRunConfiguration configuration = (HaxeTestRunConfiguration)settings.getConfiguration();
    configuration.setBuildFilePath(buildFilePath);
    // the filter pattern is deliberately untouched: the configuration's
    // editor owns it, and a launch must not erase what the user typed there
    configuration.setSingleRun(testClass, testMethod);
    if (created) {
      settings.setName(StringUtil.notNullize(configuration.suggestedName(), settings.getName()));
    }
    configuration.syncCompileStep();
    if (created) {
      runManager.addConfiguration(settings);
    }
    return settings;
  }

  private static boolean runsSelection(RunnerAndConfigurationSettings candidate,
                                       String buildFilePath,
                                       String testClass,
                                       String testMethod) {
    return candidate.getConfiguration() instanceof HaxeTestRunConfiguration configuration
           && configuration.getBuildFilePath().equals(buildFilePath)
           && configuration.getTestClass().equals(testClass)
           && configuration.getTestMethod().equals(testMethod);
  }

  /** Runs the build file's tests under the Run executor, selecting the configuration in the dropdown. */
  public static void run(Project project, String buildFilePath) {
    launch(project, buildFilePath, null, null, DefaultRunExecutor.getRunExecutorInstance());
  }

  /** Runs the build file's tests under the Debug executor - only meaningful when {@link #isDebugSupported}. */
  public static void debug(Project project, String buildFilePath) {
    launch(project, buildFilePath, null, null, DefaultDebugExecutor.getDebugExecutorInstance());
  }

  /** Runs one suite class (or one of its tests, when {@code testMethod} is set) from a gutter marker. */
  public static void runSingle(Project project,
                               String buildFilePath,
                               String testClass,
                               @Nullable String testMethod) {
    launch(project, buildFilePath, testClass, testMethod, DefaultRunExecutor.getRunExecutorInstance());
  }

  /** Debugs one suite class (or one of its tests) from a gutter marker - only meaningful when {@link #isDebugSupported}. */
  public static void debugSingle(Project project,
                                 String buildFilePath,
                                 String testClass,
                                 @Nullable String testMethod) {
    launch(project, buildFilePath, testClass, testMethod, DefaultDebugExecutor.getDebugExecutorInstance());
  }

  private static void launch(Project project,
                             String buildFilePath,
                             @Nullable String testClass,
                             @Nullable String testMethod,
                             Executor executor) {
    RunnerAndConfigurationSettings settings = findOrCreate(project, buildFilePath, testClass, testMethod);
    // Consulo: upstream's HaxeConfigurationLaunches.runSelected (v2/runconfig, still in legacy/), inlined
    RunManager.getInstance(project).setSelectedConfiguration(settings);
    // ExecutionUtil routes through restartRunProfile, which enforces
    // single-instance configurations with the stop-and-rerun dialog
    ExecutionUtil.runConfiguration(settings, executor);
  }

  /** Whether the tests build's target has a debug lane (see {@code HaxeDebugSupport.supportsTestDebug}). */
  public static boolean isDebugSupported(Project project, String buildFilePath) {
    return HaxeTestLaunchPlanner.isDebuggableTarget(project, buildFilePath);
  }

  /** The configuration's tests build file's module, resolved inside a read action; null when unresolvable. */
  @Nullable
  static Module buildFileModule(HaxeTestRunConfiguration configuration) {
    String buildFilePath = configuration.getBuildFilePath();
    if (StringUtil.isEmptyOrSpaces(buildFilePath)) return null;
    VirtualFile file = LocalFileSystem.getInstance().findFileByPath(buildFilePath);
    if (file == null) return null;
    return ReadAction.compute(() -> ModuleUtilCore.findModuleForFile(file, configuration.getProject()));
  }

  /** The tests build's classpath roots, scoping breakpoint binding and frame resolution to THIS build's files. */
  static List<String> sourceDirectories(HaxeTestRunConfiguration configuration) {
    String buildFilePath = configuration.getBuildFilePath();
    if (StringUtil.isEmptyOrSpaces(buildFilePath)) return List.of();
    return ReadAction.compute(
      () -> HaxeBuildClasspaths.sourceDirectories(configuration.getProject(), buildFilePath));
  }

  /**
   * Keys that tell the two resyncs' submissions apart: a newer submission
   * cancels the pending and running ones of its own kind only.
   */
  private static final Object ALL_CONFIGURATIONS_RESYNC = new Object();
  private static final Object ONE_CONFIGURATION_RESYNC = new Object();

  /**
   * Recomputes every test configuration's before-run compile step. Artifact
   * targets persist their compile arguments in that step, so a settings change
   * feeding into them (the live-reporter injection) must resync explicitly -
   * otherwise it only applies after the configuration is next edited.
   * The computation parses build files (PSI/VFS), so it runs in the
   * background; only the configuration mutation lands on the EDT. An event
   * burst (a Reload publishes several) ends in one recompute: a newer
   * submission cancels the ones still pending or running.
   */
  public static void resyncCompileSteps(Project project) {
    ReadAction.nonBlocking(() -> compileStepUpdates(project))
      .coalesceBy(ALL_CONFIGURATIONS_RESYNC, project)
      .expireWhen(project::isDisposed)
      .finishOnUiThread(Application::getDefaultModalityState, applications -> applications.forEach(Runnable::run))
      .submit(AppExecutorUtil.getAppExecutorService());
  }

  /** One deferred compile-step application per test configuration, computed under the caller's read action. */
  private static List<Runnable> compileStepUpdates(Project project) {
    List<Runnable> applications = new ArrayList<>();
    for (RunnerAndConfigurationSettings settings : RunManager.getInstance(project).getAllSettings()) {
      if (settings.getConfiguration() instanceof HaxeTestRunConfiguration configuration) {
        BeforeRunTask compileTask = configuration.computedCompileStep();
        applications.add(() -> configuration.applyCompileStep(compileTask));
      }
    }
    return applications;
  }

  /**
   * Recomputes ONE configuration's compile step in the background — the
   * dialog's Apply must not parse build files on the EDT (the platform even
   * applies to validation snapshots while the user types, so only the latest
   * recompute of a configuration lands). Nothing needs the result
   * synchronously: the dialog shows no step-derived field, and the
   * before-run task re-derives its arguments at launch.
   */
  public static void resyncCompileStepAsync(HaxeTestRunConfiguration configuration) {
    Project project = configuration.getProject();
    ReadAction.nonBlocking(configuration::computedCompileStep)
      .coalesceBy(ONE_CONFIGURATION_RESYNC, configuration)
      .expireWhen(project::isDisposed)
      .finishOnUiThread(Application::getDefaultModalityState, configuration::applyCompileStep)
      .submit(AppExecutorUtil.getAppExecutorService());
  }
}
