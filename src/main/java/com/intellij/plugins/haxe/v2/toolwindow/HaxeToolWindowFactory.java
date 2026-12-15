package com.intellij.plugins.haxe.v2.toolwindow;

import consulo.annotation.component.ExtensionImpl;
import consulo.application.dumb.DumbAware;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.toolWindow.ToolWindow;
import consulo.project.ui.wm.ToolWindowFactory;
import consulo.ui.ex.content.Content;
import consulo.ui.ex.toolWindow.ToolWindowAnchor;
import consulo.ui.image.Image;
import icons.HaxeIcons;

/**
 * Creates the Haxe tool window (v2), the Gradle/Maven-style side panel for Haxe projects.
 */
@ExtensionImpl
public final class HaxeToolWindowFactory implements ToolWindowFactory, DumbAware {

  /** The window's id (upstream plugin.xml {@code <toolWindow id="Haxe">}). */
  public static final String TOOL_WINDOW_ID = "Haxe";

  // Consulo: registration attributes from upstream plugin.xml
  @Override
  public String getId() {
    return TOOL_WINDOW_ID;
  }

  @Override
  public ToolWindowAnchor getAnchor() {
    return ToolWindowAnchor.RIGHT;
  }

  @Override
  public Image getIcon() {
    return HaxeIcons.HAXE_LOGO_GRAY_13;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return LocalizeValue.localizeTODO("Haxe");
  }

  @RequiredUIAccess
  @Override
  public void createToolWindowContent(Project project, ToolWindow toolWindow) {
    HaxeToolWindowPanel panel = new HaxeToolWindowPanel(project);
    Content content = toolWindow.getContentManager().getFactory().createContent(panel, "", false);
    content.setDisposer(panel);
    toolWindow.getContentManager().addContent(content);
  }
}
