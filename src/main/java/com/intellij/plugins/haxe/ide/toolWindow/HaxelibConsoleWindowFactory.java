package com.intellij.plugins.haxe.ide.toolWindow;

import consulo.application.dumb.DumbAware;
import consulo.project.Project;
import consulo.ui.ex.toolWindow.ToolWindow;
import consulo.project.ui.wm.ToolWindowFactory;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.toolWindow.haxelib.HaxelibExplorerPanel;
import consulo.ui.ex.content.Content;
import consulo.annotation.component.ExtensionImpl;

/**
 * The Haxelib tool window: a permanent Explorer tab (browse/search the
 * library catalog and the installed state), with install-command console
 * tabs appended beside it as they run.
 */
@ExtensionImpl
public class HaxelibConsoleWindowFactory implements ToolWindowFactory, DumbAware {

  /** The window's plugin.xml id — keep in sync with the {@code <toolWindow>} registration. */
  public static final String TOOL_WINDOW_ID = "Haxelib";

  @Override
  public void createToolWindowContent(Project project, ToolWindow toolWindow) {
    HaxelibExplorerPanel explorer = new HaxelibExplorerPanel(project);
    Content content = toolWindow.getContentManager().getFactory()
      .createContent(explorer, HaxeBundle.message("haxelib.explorer.tab.title"), false);
    content.setCloseable(false);
    content.setDisposer(explorer);
    toolWindow.getContentManager().addContent(content);
  }
}
