package com.intellij.plugins.haxe.runner.debugger.browser;

import consulo.webBrowser.WebBrowser;
import consulo.webBrowser.WebBrowserManager;
import org.jspecify.annotations.Nullable;

/**
 * The run configuration's view of the IDE browser registry (Settings | Tools
 * | Web Browsers): the run configuration stores only a browser id.
 * <p>
 * Consulo: the adapter-family and executable lookups are gone with the
 * vscode debug adapters - consulo-javascript's browser debugger drives the
 * browser itself.
 */
final class DebugBrowser {
  private DebugBrowser() {
  }

  /**
   * The registry browser the configuration means: the selected id, or the
   * IDE's first active browser when no explicit selection was made ("Default"
   * in the chooser). Null when the id is stale or the registry is empty.
   */
  static @Nullable WebBrowser resolve(@Nullable String browserId) {
    WebBrowserManager manager = WebBrowserManager.getInstance();
    if (browserId != null && !browserId.isBlank()) {
      return manager.findBrowserById(browserId);
    }
    return manager.getFirstActiveBrowser();
  }
}
