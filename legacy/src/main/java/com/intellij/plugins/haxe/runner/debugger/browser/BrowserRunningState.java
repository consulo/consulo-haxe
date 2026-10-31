package com.intellij.plugins.haxe.runner.debugger.browser;

import consulo.execution.DefaultExecutionResult;
import consulo.process.ExecutionException;
import consulo.execution.ExecutionResult;
import consulo.execution.executor.Executor;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import com.intellij.psi.search.ExecutionSearchScopes;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.process.ProcessHandler;
import consulo.process.ProcessOutputTypes;
import consulo.execution.runner.ProgramRunner;
import consulo.execution.ui.console.ConsoleView;
import consulo.ide.impl.idea.ide.BrowserUtil;
import consulo.webBrowser.BrowserLauncher;
import consulo.webBrowser.WebBrowser;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jspecify.annotations.Nullable;
import consulo.webBrowser.BrowserUtil;

/**
 * Plain Run for a browser configuration: no debugger, no adapter, no node —
 * just the content served and a browser pointed at it. In serve mode the
 * built-in http server hosts the content directory and LIVES UNTIL THE USER
 * PRESSES STOP (the synthetic process handler's lifetime is the server's);
 * in url mode the browser simply opens the configured address.
 *
 * The browser itself is fire-and-forget: browsers reuse an existing instance
 * and detach immediately, so its process is meaningless as a lifetime anchor.
 */
public class BrowserRunningState implements RunProfileState {
  private final BrowserRunConfiguration configuration;

  public BrowserRunningState(BrowserRunConfiguration configuration) {
    this.configuration = configuration;
  }

  @Override
  public @Nullable ExecutionResult execute(Executor executor, ProgramRunner<?> runner) throws ExecutionException {
    ContentHttpServer server = null;
    // the server is unowned until the handler takes it: anything that throws
    // before that must close it, or the port stays bound for the IDE's lifetime
    boolean handedOver = false;

    try {
      String url;
      if (configuration.isServeContent()) {
        server = createContentServer();
        url = server.getBaseUrl();
      } else {
        url = configuration.getUrl();
      }
      openBrowser(url);

      GlobalSearchScope scope = ExecutionSearchScopes.executionScope(configuration.getProject(), configuration);
      ConsoleView console = TextConsoleBuilderFactory.getInstance()
        .createBuilder(configuration.getProject(), scope)
        .getConsole();
      ServerLifetimeHandler handler = new ServerLifetimeHandler(server, buildBanner(server, url));
      console.attachToProcess(handler);
      handedOver = true;
      return new DefaultExecutionResult(console, handler);
    } finally {
      if (server != null && !handedOver) {
        server.close();
      }
    }
  }

  private String buildBanner(@Nullable ContentHttpServer server, String url) {
    StringBuilder banner = new StringBuilder();
    if (server != null) {
      banner.append(HaxeDebuggerBundle.message("browser.runner.serving",
                                               configuration.getContentRoot(), url)).append('\n');
      banner.append(HaxeDebuggerBundle.message("browser.runner.stop.hint")).append('\n');
    } else {
      banner.append(HaxeDebuggerBundle.message("browser.runner.opened", url)).append('\n');
    }
    return banner.toString();
  }

  /** The configured content directory; the run fails when it is unset or, after the build step, still absent. */
  private Path contentRoot() throws ExecutionException {
    Path root = configuration.resolveContentRootOrNull();
    if (root == null) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.no.content.root"));
    }
    if (!Files.isDirectory(root)) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.content.root.missing", root));
    }
    return root;
  }

  /** The loopback server hosting the content directory. */
  private ContentHttpServer createContentServer() throws ExecutionException {
    try {
      return new ContentHttpServer(contentRoot());
    } catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.server.failed", e.getMessage()), e);
    }
  }

  // Opens the url in the browser configured on the run configuration (the
  // IDE registry entry); with no resolvable selection the system default
  // browser opens instead.
  private void openBrowser(String url) throws ExecutionException {
    try {
      WebBrowser browser = DebugBrowser.resolve(configuration.getBrowserId());
      if (browser != null) {
        BrowserLauncher.getInstance().browse(url, browser, configuration.getProject());
      } else {
        BrowserUtil.browse(url);
      }
    } catch (RuntimeException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.browser.failed", e.getMessage()), e);
    }
  }

  /**
   * A synthetic process whose lifetime IS the content server's: alive until
   * Stop, which closes the server and ends the run session. With no server
   * (url mode) it just gives the session something to stop.
   */
  private static final class ServerLifetimeHandler extends ProcessHandler {
    private final @Nullable ContentHttpServer server;
    private final String banner;

    ServerLifetimeHandler(@Nullable ContentHttpServer server, String banner) {
      this.server = server;
      this.banner = banner;
    }

    @Override
    public void startNotify() {
      super.startNotify();
      notifyTextAvailable(banner, ProcessOutputTypes.SYSTEM);
    }

    @Override
    protected void destroyProcessImpl() {
      stopServer();
      notifyProcessTerminated(0);
    }

    @Override
    protected void detachProcessImpl() {
      stopServer();
      notifyProcessDetached();
    }

    private void stopServer() {
      if (server != null) {
        server.close();
      }
    }

    @Override
    public boolean detachIsDefault() {
      return false;
    }

    @Override
    public @Nullable OutputStream getProcessInput() {
      return null;
    }
  }
}
