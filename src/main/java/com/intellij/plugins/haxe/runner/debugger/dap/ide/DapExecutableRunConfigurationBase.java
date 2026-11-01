package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import consulo.process.ProcessHandlerBuilderFactory;
import consulo.process.ProcessHandler;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.configuration.CommandLineState;
import consulo.application.Application;
import consulo.process.ExecutionException;
import consulo.execution.executor.Executor;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.process.cmd.GeneralCommandLine;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RuntimeConfigurationError;
import consulo.execution.RuntimeConfigurationException;
import consulo.execution.RuntimeConfigurationWarning;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.project.Project;
import consulo.util.xml.serializer.InvalidDataException;
import consulo.util.xml.serializer.JDOMExternalizerUtil;
import consulo.util.xml.serializer.WriteExternalException;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.v2.buildtools.HxcppExecutables;
import com.intellij.plugins.haxe.v2.runconfig.HaxeActionBeforeRunTaskProvider;
import consulo.process.cmd.ParametersListUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.Getter;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

/**
 * Base for DAP-debugger configurations that run a compiled native executable:
 * the executable path (absolute or module-relative), an optional working
 * directory (default: the executable's directory, so relative resource
 * loading behaves like a manual launch) and program arguments — with their
 * resolution, validation, persistence and the plain-Run state. Subclasses add
 * connection-specific fields (or nothing at all).
 *
 * The validation message keys are the shared hxcpp.runner.* entries; a future
 * configuration wanting different wording overrides {@link #checkConfiguration}.
 */
public abstract class DapExecutableRunConfigurationBase extends DapRunConfigurationBase {
  private static final String EXECUTABLE = "executable";
  private static final String WORKING_DIRECTORY = "workingDirectory";
  private static final String PROGRAM_ARGUMENTS = "programArguments";

  @Getter private String executablePath = "";
  @Getter private String workingDirectory = "";
  @Getter private String programArguments = "";

  protected DapExecutableRunConfigurationBase(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  // --- settings (setters normalize their input, so they stay hand-written) ---

  public void setExecutablePath(@Nullable String path) {
    executablePath = path == null ? "" : path;
  }

  public void setWorkingDirectory(@Nullable String directory) {
    workingDirectory = directory == null ? "" : directory;
  }

  public void setProgramArguments(@Nullable String arguments) {
    programArguments = arguments == null ? "" : arguments;
  }

  // --- validation ---

  @Override
  public void checkConfiguration() throws RuntimeConfigurationException {
    if (getConfigurationModule().getModule() == null) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("hxcpp.runner.no.module"));
    }
    if (executablePath.isBlank()) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("hxcpp.runner.no.executable"));
    }
    Path executable = resolveExecutableOrNull();
    if (executable == null && usesBuiltExecutable()) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("hxcpp.runner.executable.unresolved"));
    }
    if (executable == null || !Files.isRegularFile(executable)) {
      throw new RuntimeConfigurationWarning(
        HaxeDebuggerBundle.message("hxcpp.runner.executable.missing", missingExecutableText(executable)));
    }
  }

  // Resolution stays inside the supplier: getState runs before before-launch
  // tasks, so an executable a build step produces may not exist yet.
  @Override
  public RunProfileState getState(Executor executor, ExecutionEnvironment env) throws ExecutionException {
    requireModule();
    return new CommandLineState(env) {
      @Override
      protected ProcessHandler startProcess() throws ExecutionException {
        ProcessHandler handler = startProcessHandler(createCommandLine());
        ProcessTerminatedListener.attach(handler, getProject());
        return handler;
      }
    };
  }

  /** The handler a run or debug session starts the executable with. */
  public static ProcessHandler startProcessHandler(GeneralCommandLine commandLine) throws ExecutionException {
    return Application.get().getInstance(ProcessHandlerBuilderFactory.class)
      .newBuilder(commandLine)
      .colored()
      .killable()
      .build();
  }

  // --- resolution ---

  public Path resolveExecutable() throws ExecutionException {
    Path executable = resolveExecutableOrNull();
    if (executable == null && usesBuiltExecutable()) {
      throw new ExecutionException(HaxeDebuggerBundle.message("hxcpp.runner.executable.unresolved"));
    }
    if (executable == null || !Files.isRegularFile(executable)) {
      throw new ExecutionException(HaxeDebuggerBundle.message("hxcpp.runner.executable.missing", missingExecutableText(executable)));
    }
    return executable;
  }

  /**
   * The executable this configuration runs, whether it exists yet or not; for
   * {@code ${executable}} the one its Haxe build step writes for the current
   * launch. Null when unset or unresolvable.
   */
  public @Nullable Path resolveExecutableOrNull() {
    if (executablePath.isBlank()) return null;
    if (usesBuiltExecutable()) return HaxeActionBeforeRunTaskProvider.builtExecutable(this);
    return resolveAgainstModule(executablePath);
  }

  private boolean usesBuiltExecutable() {
    return HxcppExecutables.EXECUTABLE_VARIABLE.equals(executablePath.trim());
  }

  /** The executable as a missing-file message names it: the resolved path when there is one. */
  private String missingExecutableText(@Nullable Path executable) {
    if (executable != null) return executable.toString();
    return executablePath.isBlank() ? "<not set>" : executablePath;
  }

  /** The working directory: the explicit setting (a relative one resolved against the module folder, like the executable), else the executable's directory. */
  public @Nullable Path resolveWorkingDirectory() {
    if (!workingDirectory.isBlank()) {
      return resolveAgainstModule(workingDirectory);
    }
    Path executable = resolveExecutableOrNull();
    return executable != null ? executable.getParent() : null;
  }

  /** The executable invocation for this configuration (debug runners add env vars on top). */
  public GeneralCommandLine createCommandLine() throws ExecutionException {
    Path executable = resolveExecutable();
    Path workDir = resolveWorkingDirectory();
    GeneralCommandLine commandLine = new GeneralCommandLine()
      .withExePath(executable.toString())
      .withWorkDirectory(workDir != null ? workDir.toString() : null);
    if (!programArguments.isBlank()) {
      commandLine.addParameters(ParametersListUtil.parse(programArguments));
    }
    return commandLine;
  }

  // --- persistence ---

  @Override
  public void readExternal(Element element) throws InvalidDataException {
    super.readExternal(element);
    readModule(element);
    executablePath = orEmpty(JDOMExternalizerUtil.readField(element, EXECUTABLE));
    workingDirectory = orEmpty(JDOMExternalizerUtil.readField(element, WORKING_DIRECTORY));
    programArguments = orEmpty(JDOMExternalizerUtil.readField(element, PROGRAM_ARGUMENTS));
  }

  @Override
  public void writeExternal(Element element) throws WriteExternalException {
    super.writeExternal(element); // also serializes the module
    JDOMExternalizerUtil.writeField(element, EXECUTABLE, executablePath);
    JDOMExternalizerUtil.writeField(element, WORKING_DIRECTORY, workingDirectory);
    JDOMExternalizerUtil.writeField(element, PROGRAM_ARGUMENTS, programArguments);
  }
}
