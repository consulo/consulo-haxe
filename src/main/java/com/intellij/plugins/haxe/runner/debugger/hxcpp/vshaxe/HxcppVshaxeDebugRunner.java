package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe.adapter.HxcppDebugAdapter;
import com.intellij.plugins.haxe.v2.runconfig.HaxeActionBeforeRunTaskProvider;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.FileDocumentManager;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.debug.XDebugProcess;
import consulo.execution.debug.XDebugProcessStarter;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.ui.RunContentDescriptor;
import consulo.module.Module;
import consulo.module.content.ModuleRootManager;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Debug runner for the HXCPP (vshaxe debug server) configuration. Keys on
 * {@link HxcppVshaxeRunConfiguration} only, so no other debug runner is
 * involved. The adapter's listener is bound BEFORE spawning the debuggee —
 * the executable's embedded debug server connects out during startup and
 * holds the program before {@code main} until configuration is done, so
 * breakpoints are always installed before user code runs.
 * <p>
 * Consulo: a consulo-dap session ({@link HxcppVshaxeDebugProcess}) instead of
 * upstream's DapDebugRunnerBase.
 */
@ExtensionImpl
public class HxcppVshaxeDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "HxcppVshaxeDebugRunner";
  /** Generous: the debuggee connects during process startup, typically instantly. */
  private static final long DEBUGGEE_CONNECT_TIMEOUT_MILLIS = 30_000;

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof HxcppVshaxeRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    HxcppVshaxeRunConfiguration configuration = (HxcppVshaxeRunConfiguration)env.getRunProfile();
    Module module = configuration.requireModule();
    configuration.resolveExecutable();
    String debugHost = configuration.getDebugHost();
    int debugPort = configuration.resolveDebugPort();
    List<String> sourceDirectories = sourceDirectories(configuration, module);

    FileDocumentManager.getInstance().saveAllDocuments();

    HxcppDebugAdapter adapter;
    try {
      // one debug session per port: the port is baked into the executable at
      // compile time, so a second concurrent session cannot get its own
      adapter = new HxcppDebugAdapter(debugHost, debugPort, DEBUGGEE_CONNECT_TIMEOUT_MILLIS);
    }
    catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("hxcpp.runner.port.busy", debugHost, debugPort, e.getMessage()));
    }

    ProcessHandler processHandler;
    try {
      processHandler = DapExecutableRunConfigurationBase.startProcessHandler(configuration.createCommandLine());
    }
    catch (ExecutionException e) {
      try {
        adapter.close();
      }
      catch (IOException ignored) {
      }
      throw e;
    }
    ProcessTerminatedListener.attach(processHandler, project);

    XDebugSession session = XDebuggerManager.getInstance(project).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) {
        HxcppVshaxeDebugProcess process = new HxcppVshaxeDebugProcess(session, adapter, processHandler, sourceDirectories);
        process.start();
        return process;
      }
    });
    return session.getRunContentDescriptor();
  }

  /** The build step's classpaths; without a build step the module's source roots stand in for them. */
  private static List<String> sourceDirectories(HxcppVshaxeRunConfiguration configuration, Module module) {
    List<String> buildStepDirectories = HaxeActionBeforeRunTaskProvider.buildStepSourceDirectories(configuration);
    if (!buildStepDirectories.isEmpty()) return buildStepDirectories;
    List<String> directories = new ArrayList<>();
    for (VirtualFile root : ModuleRootManager.getInstance(module).getSourceRoots()) {
      directories.add(root.getPath());
    }
    return directories;
  }
}
