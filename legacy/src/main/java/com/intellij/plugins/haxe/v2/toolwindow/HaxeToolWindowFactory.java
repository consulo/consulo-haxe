package com.intellij.plugins.haxe.v2.toolwindow;

import consulo.application.dumb.DumbAware;
import consulo.project.Project;
import consulo.ui.ex.toolWindow.ToolWindow;
import consulo.project.ui.wm.ToolWindowFactory;
import consulo.ui.ex.content.Content;
import consulo.ui.ex.content.ContentFactory;

/**
 * Creates the Haxe tool window (v2), the Gradle/Maven-style side panel for Haxe projects.
 */
public final class HaxeToolWindowFactory implements ToolWindowFactory, DumbAware {

  @Override
  public void createToolWindowContent(Project project, ToolWindow toolWindow) {
    HaxeToolWindowPanel panel = new HaxeToolWindowPanel(project);
    Content content = ContentFactory.getInstance().createContent(panel, "", false);
    content.setDisposer(panel);
    toolWindow.getContentManager().addContent(content);
  }
}
