package com.intellij.plugins.haxe.runner.debugger.hxcpp.vshaxe;

import consulo.process.ExecutionException;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableFragment;
import consulo.execution.configuration.RuntimeConfigurationError;
import consulo.execution.RuntimeConfigurationException;
import consulo.project.Project;
import consulo.util.xml.serializer.InvalidDataException;
import consulo.util.xml.serializer.JDOMExternalizerUtil;
import consulo.util.xml.serializer.WriteExternalException;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions;
import lombok.Getter;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * An HXCPP (vshaxe debug server) run/debug configuration: the shared
 * executable configuration plus the debug host/port. For debugging, the
 * executable must have been compiled with {@code -debug} and {@code -lib
 * hxcpp-debug-server} ({@link HaxeDebugAdditions#VSHAXE_DEBUG_SERVER_LIB},
 * which a Run Haxe action step adds on Debug); its embedded debug server
 * connects out to host:port, which are compile-time defines in the executable
 * (HXCPP_DEBUG_HOST/HXCPP_DEBUG_PORT) — the fields here are prefilled with
 * the protocol defaults and only need changing when the build overrides them.
 */
public class HxcppVshaxeRunConfiguration extends DapExecutableRunConfigurationBase {
  public static final String DEFAULT_DEBUG_HOST = "127.0.0.1";
  public static final int DEFAULT_DEBUG_PORT = 6972;

  private static final String DEBUG_HOST = "debugHost";
  private static final String DEBUG_PORT = "debugPort";

  @Getter private String debugHost = DEFAULT_DEBUG_HOST;
  @Getter private String debugPort = Integer.toString(DEFAULT_DEBUG_PORT);

  public HxcppVshaxeRunConfiguration(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  public void setDebugHost(@Nullable String host) {
    debugHost = host == null || host.isBlank() ? DEFAULT_DEBUG_HOST : host.trim();
  }

  public void setDebugPort(@Nullable String port) {
    debugPort = port == null || port.isBlank() ? Integer.toString(DEFAULT_DEBUG_PORT) : port.trim();
  }

  int resolveDebugPort() throws ExecutionException {
    int port = parsedDebugPort();
    if (port < 0) {
      throw new ExecutionException(HaxeDebuggerBundle.message("hxcpp.runner.bad.port"));
    }
    return port;
  }

  private int parsedDebugPort() {
    try {
      int port = Integer.parseInt(debugPort);
      return port >= 1 && port <= 65535 ? port : -1;
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  // Consulo: fragments instead of upstream's HxcppVshaxeRunConfigurationEditor
  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return List.of(new DapExecutableFragment(), new HxcppVshaxeDebugServerFragment());
  }

  @Override
  public void checkConfiguration() throws RuntimeConfigurationException {
    super.checkConfiguration();
    if (parsedDebugPort() < 0) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("hxcpp.runner.bad.port"));
    }
  }

  // --- persistence ---

  @Override
  public void readExternal(Element element) throws InvalidDataException {
    super.readExternal(element);
    setDebugHost(JDOMExternalizerUtil.readField(element, DEBUG_HOST));
    setDebugPort(JDOMExternalizerUtil.readField(element, DEBUG_PORT));
  }

  @Override
  public void writeExternal(Element element) throws WriteExternalException {
    super.writeExternal(element);
    JDOMExternalizerUtil.writeField(element, DEBUG_HOST, debugHost);
    JDOMExternalizerUtil.writeField(element, DEBUG_PORT, debugPort);
  }
}
