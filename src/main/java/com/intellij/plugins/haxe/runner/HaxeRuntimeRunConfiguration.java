package com.intellij.plugins.haxe.runner;

import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.process.ExecutionException;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.RunConfiguration;
import consulo.execution.configuration.RuntimeConfigurationError;
import consulo.execution.RuntimeConfigurationException;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import consulo.process.cmd.ParametersListUtil;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * A run-only configuration that starts a runtime with the build output as its
 * program argument (neko on a {@code .n}, node on a {@code .js}), or a
 * packaged launcher directly. An empty executable - or the runtime's bare
 * name - means the RUNTIME, resolved at LAUNCH time through the shared
 * precedence (Build Tools setting, SDK, PATH), never a path baked at
 * creation that a settings change could not reach.
 */
public abstract class HaxeRuntimeRunConfiguration extends DapExecutableRunConfigurationBase {

  protected HaxeRuntimeRunConfiguration(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  /** The runtime's bare executable name: {@code neko}, {@code node}. */
  protected abstract String runtimeName();

  /** The runtime as the shared precedence finds it; null, or a path to nothing, when there is none. */
  @Nullable
  protected abstract String locateRuntime();

  /** Why a launch cannot start without the runtime, and where to configure it. */
  protected abstract String runtimeMissingMessage();

  /** The editor's hint under the executable field. */
  protected abstract String executableHint();

  // Consulo: the shared executable fragment replaces upstream's HaxeRuntimeRunConfigurationEditor
  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return List.of(new DapExecutableFragment(LocalizeValue.of(executableHint())));
  }

  private boolean usesResolvedRuntime() {
    String path = getExecutablePath();
    return path.isBlank() || path.equals(runtimeName()) || path.equals(runtimeName() + ".exe");
  }

  @Override
  public Path resolveExecutable() throws ExecutionException {
    if (!usesResolvedRuntime()) {
      return super.resolveExecutable();
    }
    String runtime = locateRuntime();
    if (runtime == null || !Files.isRegularFile(Path.of(runtime))) {
      throw new ExecutionException(runtimeMissingMessage());
    }
    return Path.of(runtime);
  }

  /** With the runtime as the executable, a blank working directory is the script's folder, not the runtime's. */
  @Override
  public @Nullable Path resolveWorkingDirectory() {
    if (!getWorkingDirectory().isBlank() || !usesResolvedRuntime()) {
      return super.resolveWorkingDirectory();
    }
    List<String> arguments = ParametersListUtil.parse(getProgramArguments());
    Path script = arguments.isEmpty() ? null : resolveAgainstModule(arguments.getFirst());
    return script != null ? script.getParent() : super.resolveWorkingDirectory();
  }

  @Override
  public void checkConfiguration() throws RuntimeConfigurationException {
    if (!usesResolvedRuntime()) {
      super.checkConfiguration();
      return;
    }
    // the runtime is resolved at launch; only the module needs to exist here
    if (getConfigurationModule().getModule() == null) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("hxcpp.runner.no.module"));
    }
  }
}
