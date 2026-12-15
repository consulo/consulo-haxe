package com.intellij.plugins.haxe.v2.testing.run;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.config.HaxeTarget;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import com.intellij.plugins.haxe.runner.debugger.eval.EvalDebugAdapter;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.intellij.HxcppIntellijDebugProcess;
import com.intellij.plugins.haxe.runner.debugger.interp.InterpDebugProcess;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import com.intellij.plugins.haxe.v2.buildtools.HaxeUnsavedDocuments;
import com.intellij.plugins.haxe.v2.testing.run.HaxeTestLaunchPlanner.Plan;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.ReadAction;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.debug.XDebugProcess;
import consulo.execution.debug.XDebugProcessStarter;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import consulo.execution.executor.Executor;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.test.sm.SMTestRunnerConnectionUtil;
import consulo.execution.ui.ExecutionConsole;
import consulo.execution.ui.RunContentDescriptor;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.process.cmd.GeneralCommandLine;
import consulo.project.Project;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;

/**
 * Debug executor for Haxe unit-test configurations, dispatching on the launch
 * plan's target. A single-stage interp build debugs through the eval lane
 * (the compile IS the debuggee: haxe spawned with {@code -D eval-debugger}
 * pointing at the in-process adapter, which holds execution until
 * breakpoints are installed); a desktop C++ binary debugs through its
 * embedded intellij-hxcpp-debug-server (compiled in by the before-run step's
 * debug additions, connecting out via the HXCPP_DEBUG_HOST/PORT env vars).
 * In every lane the session console is an SM test console: the TeamCity
 * messages on the debuggee's stdout drive the test tree while breakpoints
 * work. For artifact targets, the before-run compile step attached by
 * {@code HaxeTestRunConfiguration.syncCompileStep()} builds with the
 * framework defines (plus the debug additions) before the session starts.
 * <p>
 * Consulo: the lanes run on the consulo-dap debug processes of the program
 * configurations ({@link InterpDebugProcess}, {@link HxcppIntellijDebugProcess}).
 * TODO Consulo: the HashLink lane (its adapter launches the program, so the
 * output arrives as DAP output events the SM console does not parse), the
 * node lane (vscode-js-debug, not used here) and the browser lane are not
 * ported; Flash tests debug through upstream's HaxeTestFlashDebugRunner
 * (fdb), still in legacy/.
 */
@ExtensionImpl
public class HaxeTestDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "HaxeTestDebugRunner";
  /** Generous: the eval VM / the debug server connects during startup, typically instantly. */
  private static final long CONNECT_TIMEOUT_MILLIS = 30_000;

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof HaxeTestRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    HaxeTestRunConfiguration configuration = (HaxeTestRunConfiguration)env.getRunProfile();
    HaxeProjectTrust.requireTrustForRun(project);
    HaxeUnsavedDocuments.saveAll();
    Plan plan = debuggablePlan(configuration);
    List<String> sourceDirectories = HaxeTestRunConfigurations.sourceDirectories(configuration);
    Executor executor = env.getExecutor();

    XDebugSession session;
    if (plan.singleStage()) {
      session = startInterpSession(env, configuration, plan, sourceDirectories, executor);
    }
    else {
      session = startHxcppSession(env, configuration, plan, sourceDirectories, executor);
    }
    return session.getRunContentDescriptor();
  }

  /** The plan's compile command (framework defines included) IS the debuggee - the eval VM inside it connects out to the adapter's port. */
  private static XDebugSession startInterpSession(ExecutionEnvironment env,
                                                  HaxeTestRunConfiguration configuration,
                                                  Plan plan,
                                                  List<String> sourceDirectories,
                                                  Executor executor) throws ExecutionException {
    EvalDebugAdapter adapter;
    try {
      adapter = new EvalDebugAdapter(CONNECT_TIMEOUT_MILLIS);
    }
    catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("interp.runner.listener.failed", e.getMessage()));
    }
    ProcessHandler processHandler;
    try {
      List<String> command = new ArrayList<>(plan.command());
      // -debug, which every lane's debug build compiles with, and the define that makes the VM connect
      command.addAll(List.of("-debug", "-D", "eval-debugger=127.0.0.1:" + adapter.getVmPort()));
      processHandler = startProcess(env, new GeneralCommandLine(command).withWorkDirectory(plan.workDirectory()));
    }
    catch (ExecutionException e) {
      try {
        adapter.close();
      }
      catch (IOException ignored) {
      }
      throw e;
    }
    ExecutionConsole console = testConsole(configuration, processHandler, executor);
    return XDebuggerManager.getInstance(env.getProject()).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) {
        InterpDebugProcess process = new InterpDebugProcess(session, adapter, processHandler, sourceDirectories) {
          @Override
          public ExecutionConsole createConsole() {
            return console;
          }
        };
        process.start();
        return process;
      }
    });
  }

  /** The binary's embedded debug server (compiled in by the debug additions) connects out to a loopback listener during startup. */
  private static XDebugSession startHxcppSession(ExecutionEnvironment env,
                                                 HaxeTestRunConfiguration configuration,
                                                 Plan plan,
                                                 List<String> sourceDirectories,
                                                 Executor executor) throws ExecutionException {
    ServerSocket listener;
    try {
      listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
    }
    catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("hxcpp.intellij.runner.listen.failed", e.getMessage()));
    }
    ProcessHandler processHandler;
    try {
      GeneralCommandLine commandLine = new GeneralCommandLine(plan.command())
        .withWorkDirectory(plan.workDirectory())
        .withEnvironment(HxcppIntellijDebugProcess.ENV_DEBUG_HOST, listener.getInetAddress().getHostAddress())
        .withEnvironment(HxcppIntellijDebugProcess.ENV_DEBUG_PORT, Integer.toString(listener.getLocalPort()));
      processHandler = startProcess(env, commandLine);
    }
    catch (ExecutionException e) {
      try {
        listener.close();
      }
      catch (IOException ignored) {
      }
      throw e;
    }
    ExecutionConsole console = testConsole(configuration, processHandler, executor);
    return XDebuggerManager.getInstance(env.getProject()).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) {
        HxcppIntellijDebugProcess process = new HxcppIntellijDebugProcess(session, listener, processHandler, sourceDirectories) {
          @Override
          public ExecutionConsole createConsole() {
            return console;
          }
        };
        process.start();
        return process;
      }
    });
  }

  private static ProcessHandler startProcess(ExecutionEnvironment env, GeneralCommandLine commandLine) throws ExecutionException {
    ProcessHandler processHandler = DapExecutableRunConfigurationBase.startProcessHandler(commandLine);
    ProcessTerminatedListener.attach(processHandler, env.getProject());
    return processHandler;
  }

  /** The session console: the SM test console parsing the debuggee's TeamCity stream. */
  private static ExecutionConsole testConsole(HaxeTestRunConfiguration configuration,
                                              ProcessHandler processHandler,
                                              Executor executor) throws ExecutionException {
    return SMTestRunnerConnectionUtil.createAndAttachConsole(HaxeTestRunConfiguration.TEST_FRAMEWORK_NAME,
                                                             processHandler,
                                                             configuration.createTestConsoleProperties(executor));
  }

  /** The launch plan, required to be a debuggable shape: a desktop C++ binary or a single-stage interp build. */
  private static Plan debuggablePlan(HaxeTestRunConfiguration configuration) throws ExecutionException {
    Plan plan = ReadAction.compute(() -> HaxeTestLaunchPlanner.planForDebug(configuration));
    boolean debuggable = plan.singleStage() || plan.target() == HaxeTarget.CPP;
    if (!debuggable) {
      throw new ExecutionException(HaxeBundle.message("haxe.test.debug.unsupported.target"));
    }
    return plan;
  }
}
