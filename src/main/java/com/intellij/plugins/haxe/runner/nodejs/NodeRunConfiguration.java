package com.intellij.plugins.haxe.runner.nodejs;

import consulo.execution.configuration.ConfigurationFactory;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.HaxeRuntimeRunConfiguration;
import com.intellij.plugins.haxe.runner.debugger.javascript.AdapterPin;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import org.jspecify.annotations.Nullable;

/**
 * A Node.js application run configuration: the node runtime with the
 * compiled {@code .js} script as its program argument. Run, and Debug
 * through {@link NodeDebugRunner}.
 */
// TODO: a profiler lane over the inspector protocol's CPU profiler
public class NodeRunConfiguration extends HaxeRuntimeRunConfiguration {

  public NodeRunConfiguration(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  @Override
  protected String runtimeName() {
    return "node";
  }

  @Override
  protected @Nullable String locateRuntime() {
    return HaxeToolPathResolver.resolveNodeExecutable(getProject(), null);
  }

  @Override
  protected String runtimeMissingMessage() {
    return HaxeDebuggerBundle.message("node.runner.runtime.missing");
  }

  @Override
  protected String executableHint() {
    return HaxeDebuggerBundle.message("node.runner.editor.executable.hint");
  }

  @Override
  protected AdapterPin debugAdapter() {
    return AdapterPin.JS_DEBUG;
  }
}
