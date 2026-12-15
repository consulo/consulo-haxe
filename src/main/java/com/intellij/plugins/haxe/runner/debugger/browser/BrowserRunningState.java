package com.intellij.plugins.haxe.runner.debugger.browser;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.builtinWebServer.BuiltInServerManager;
import consulo.execution.DefaultExecutionResult;
import consulo.execution.ExecutionResult;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.executor.Executor;
import consulo.execution.runner.ProgramRunner;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.process.ExecutionException;
import consulo.process.NopProcessHandler;
import consulo.process.ProcessOutputTypes;
import consulo.util.io.Url;
import consulo.util.io.Urls;
import consulo.webBrowser.BrowserLauncher;
import consulo.webBrowser.WebBrowser;
import org.jspecify.annotations.Nullable;

/**
 * Plain Run of a {@link BrowserRunConfiguration}: opens the page in the
 * configured browser, no debugger. The run session stays alive until Stop.
 * <p>
 * Consulo: the content is served by the IDE's built-in web server, which
 * outlives the run, instead of upstream's per-run content server.
 */
public class BrowserRunningState implements RunProfileState {
  private final BrowserRunConfiguration configuration;

  public BrowserRunningState(BrowserRunConfiguration configuration) {
    this.configuration = configuration;
  }

  @Override
  public @Nullable ExecutionResult execute(Executor executor, ProgramRunner runner) throws ExecutionException {
    String url = configuration.resolvePageUrl();
    openBrowser(signIfOnBuiltInServer(url));

    ConsoleView console = TextConsoleBuilderFactory.getInstance().createBuilder(configuration.getProject()).getConsole();
    String banner = configuration.isServeContent()
                    ? HaxeDebuggerBundle.message("browser.runner.serving", configuration.getContentRoot(), url) + "\n"
                    : HaxeDebuggerBundle.message("browser.runner.opened", url) + "\n";
    PageLifetimeHandler handler = new PageLifetimeHandler(banner);
    console.attachToProcess(handler);
    return new DefaultExecutionResult(console, handler);
  }

  /** The built-in web server answers only requests that carry its auth token (or the cookie it sets for it). */
  static String signIfOnBuiltInServer(String url) {
    BuiltInServerManager serverManager = BuiltInServerManager.getInstance();
    Url parsed = Urls.parseEncoded(url);
    if (parsed == null || !serverManager.isOnBuiltInWebServer(parsed)) {
      return url;
    }
    return serverManager.addAuthToken(parsed).toExternalForm();
  }

  // Opens the url in the browser configured on the run configuration (the
  // IDE registry entry); with no resolvable selection the default browser opens instead.
  private void openBrowser(String url) throws ExecutionException {
    try {
      WebBrowser browser = DebugBrowser.resolve(configuration.getBrowserId());
      BrowserLauncher.getInstance().browse(url, browser, configuration.getProject());
    }
    catch (RuntimeException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.browser.failed", e.getMessage()), e);
    }
  }

  /** A synthetic process that gives the run session something to stop. */
  private static final class PageLifetimeHandler extends NopProcessHandler {
    private final String banner;

    PageLifetimeHandler(String banner) {
      this.banner = banner;
    }

    @Override
    public void startNotify() {
      super.startNotify();
      notifyTextAvailable(banner, ProcessOutputTypes.SYSTEM);
    }
  }
}
