package com.intellij.plugins.haxe.runner.debugger.browser;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapRunConfigurationBase;
import consulo.application.ReadAction;
import consulo.builtinWebServer.BuiltInServerManager;
import consulo.builtinWebServer.webServer.WebServerPathToFileManager;
import consulo.execution.RuntimeConfigurationException;
import consulo.execution.RuntimeConfigurationWarning;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RuntimeConfigurationError;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.executor.Executor;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.process.ExecutionException;
import consulo.project.Project;
import consulo.util.xml.serializer.InvalidDataException;
import consulo.util.xml.serializer.JDOMExternalizerUtil;
import consulo.util.xml.serializer.WriteExternalException;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import lombok.Getter;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Run (and debug) a haxe -js build in a browser. Two content modes:
 *
 * <ul>
 *   <li>SERVE: the IDE's built-in web server serves the configured content
 *       directory (compiled js + source map + index.html) and the browser is
 *       pointed at it;</li>
 *   <li>URL: the user's own server hosts the app; the browser is pointed at
 *       the configured URL.</li>
 * </ul>
 *
 * The browser comes from the IDE's browser registry (Settings | Tools | Web
 * Browsers).
 * <p>
 * Consulo: Debug goes through consulo-javascript's browser debugger (see
 * {@link BrowserDebugRunner}); breakpoints in .hx files map through the
 * compiler's source maps ({@code HaxeSourceMappedBreakpointTypeProvider}).
 * Upstream's vscode debug adapters (firefox / js-debug, downloaded on
 * demand), its own content server and the CDP profiling lane are not ported.
 */
public class BrowserRunConfiguration extends DapRunConfigurationBase {
  private static final String URL = "url";
  private static final String SERVE_CONTENT = "serveContent";
  private static final String CONTENT_ROOT = "contentRoot";
  private static final String BROWSER_ID = "browserId";
  private static final String INDEX_FILE = "index.html";

  @Getter private String url = "";
  @Getter private boolean serveContent = true;
  @Getter private String contentRoot = "";
  @Getter private String browserId = "";

  public BrowserRunConfiguration(String name, Project project, ConfigurationFactory factory) {
    super(name, project, factory);
  }

  public void setUrl(@Nullable String value) {
    url = value == null ? "" : value;
  }

  public void setServeContent(boolean value) {
    serveContent = value;
  }

  public void setContentRoot(@Nullable String value) {
    contentRoot = value == null ? "" : value;
  }

  public void setBrowserId(@Nullable String value) {
    browserId = value == null ? "" : value;
  }

  // --- validation ---

  @Override
  public void checkConfiguration() throws RuntimeConfigurationException {
    if (getConfigurationModule().getModule() == null) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("browser.runner.no.module"));
    }
    if (serveContent) {
      Path root = resolveContentRootOrNull();
      if (root == null) {
        throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("browser.runner.no.content.root"));
      }
      // a warning, not an error: the Before launch build step creates the
      // directory, and this check runs before that step; the launch itself
      // fails with the same message when it is still missing afterwards
      if (!Files.isDirectory(root)) {
        throw new RuntimeConfigurationWarning(
          HaxeDebuggerBundle.message("browser.runner.content.root.missing", contentRoot));
      }
    }
    else if (url.isBlank()) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message("browser.runner.no.url"));
    }
    if (DebugBrowser.resolve(browserId) == null) {
      throw new RuntimeConfigurationError(HaxeDebuggerBundle.message(
        browserId.isBlank() ? "browser.runner.browser.none" : "browser.runner.browser.selection.gone"));
    }
  }

  /** The content directory: the setting, module-relative when not absolute. */
  public @Nullable Path resolveContentRootOrNull() {
    return contentRoot.isBlank() ? null : resolveAgainstModule(contentRoot);
  }

  /**
   * The page the browser opens: the configured URL, or the content
   * directory's {@code index.html} (the directory itself without one) on the
   * built-in web server, which serves the project's files under
   * {@code /<project name>/}.
   */
  String resolvePageUrl() throws ExecutionException {
    if (!serveContent) {
      return url;
    }
    Path root = resolveContentRootOrNull();
    if (root == null) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.no.content.root"));
    }
    VirtualFile directory = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(root);
    if (directory == null || !directory.isDirectory()) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.content.root.missing", root));
    }
    VirtualFile index = directory.findChild(INDEX_FILE);
    VirtualFile page = index != null ? index : directory;
    String path = ReadAction.compute(() -> WebServerPathToFileManager.getInstance(getProject()).getPath(page));
    if (path == null) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.content.root.not.served", root));
    }
    int port = BuiltInServerManager.getInstance().waitForStart().getPort();
    return "http://localhost:" + port + "/" + getProject().getName() + "/" + path;
  }

  // Run opens the page; the debug runner hands the page to consulo-javascript's browser debugger
  @Override
  public RunProfileState getState(Executor executor, ExecutionEnvironment env) throws ExecutionException {
    requireModule();
    return new BrowserRunningState(this);
  }

  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return List.of(new BrowserFragment());
  }

  // --- persistence ---

  @Override
  public void readExternal(Element element) throws InvalidDataException {
    super.readExternal(element);
    url = orEmpty(JDOMExternalizerUtil.readField(element, URL));
    // absent field keeps the field default (serve mode) - parsing "" would
    // silently turn it off
    String storedServeContent = JDOMExternalizerUtil.readField(element, SERVE_CONTENT);
    if (storedServeContent != null) {
      serveContent = Boolean.parseBoolean(storedServeContent);
    }
    contentRoot = orEmpty(JDOMExternalizerUtil.readField(element, CONTENT_ROOT));
    browserId = orEmpty(JDOMExternalizerUtil.readField(element, BROWSER_ID));
  }

  @Override
  public void writeExternal(Element element) throws WriteExternalException {
    super.writeExternal(element); // also serializes the module
    JDOMExternalizerUtil.writeField(element, URL, url);
    JDOMExternalizerUtil.writeField(element, SERVE_CONTENT, Boolean.toString(serveContent));
    JDOMExternalizerUtil.writeField(element, CONTENT_ROOT, contentRoot);
    JDOMExternalizerUtil.writeField(element, BROWSER_ID, browserId);
  }
}
