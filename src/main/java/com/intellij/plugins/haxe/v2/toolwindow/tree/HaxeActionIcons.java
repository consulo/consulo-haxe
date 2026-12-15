package com.intellij.plugins.haxe.v2.toolwindow.tree;

import consulo.application.AllIcons;

import consulo.ui.image.Image;

/** The icon an action shows wherever it is listed: the tool window rows, the Run before list and its popup. */
public final class HaxeActionIcons {

  private HaxeActionIcons() {
  }

  /** Actions that only produce output get the build hammer; ones that run something keep the play icon. */
  public static Image forAction(String actionName) {
    boolean buildAction = actionName.equalsIgnoreCase("build")
                          || actionName.equalsIgnoreCase("compile")
                          || actionName.equalsIgnoreCase("clean");
    return buildAction ? AllIcons.Actions.Compile : AllIcons.Actions.Execute;
  }
}
