package com.intellij.plugins.haxe.runner.debugger;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.HaxeDapDebugProcess;
import consulo.annotation.component.ExtensionImpl;
import consulo.configurable.Configurable;
import consulo.configurable.ProjectConfigurable;
import consulo.configurable.SimpleConfigurableByProperties;
import consulo.configurable.StandardConfigurableIds;
import consulo.disposer.Disposable;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;
import jakarta.inject.Inject;

/**
 * The Haxe debugger settings page.
 * <p>
 * Consulo: built with the unified UI instead of upstream's HaxeDebuggerSettingsForm.
 */
@ExtensionImpl
public final class HaxeDebuggerSettingsConfigurable extends SimpleConfigurableByProperties
  implements ProjectConfigurable, Configurable.NoScroll {
  private final Project project;

  @Inject
  public HaxeDebuggerSettingsConfigurable(Project project) {
    this.project = project;
  }

  @Override
  public String getId() {
    return "haxe.debugger.settings";
  }

  @Override
  public String getParentId() {
    return StandardConfigurableIds.EXECUTION_GROUP;
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeDebuggerBundle.messageValue("haxe.debugger.settings.display.name");
  }

  @RequiredUIAccess
  @Override
  protected Component createLayout(PropertyBuilder propertyBuilder, Disposable uiDisposable) {
    HaxeDebuggerSettings settings = HaxeDebuggerSettings.getInstance(project);
    VerticalLayout root = VerticalLayout.create();
    CheckBox renderWithToString = CheckBox.create(HaxeDebuggerBundle.messageValue("haxe.debugger.render.tostring"));
    propertyBuilder.add(renderWithToString, settings::isRenderObjectsWithToString, this::applyRenderWithToString);
    root.add(renderWithToString);
    root.add(Label.create(HaxeDebuggerBundle.messageValue("haxe.debugger.render.tostring.warning")));
    return root;
  }

  private void applyRenderWithToString(boolean enabled) {
    if (HaxeDebuggerSettings.getInstance(project).isRenderObjectsWithToString() == enabled) {
      return;
    }
    HaxeDebuggerSettings.getInstance(project).setRenderObjectsWithToString(enabled);
    // live: every running Haxe session re-renders with the new labels
    for (XDebugSession session : XDebuggerManager.getInstance(project).getDebugSessions()) {
      if (session.getDebugProcess() instanceof HaxeDapDebugProcess process) {
        process.pushToStringRendering(enabled);
      }
    }
  }
}
