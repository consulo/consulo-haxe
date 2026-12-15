package com.intellij.plugins.haxe.profiler.bridge;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.data.HaxeChartedProfilerData;
import com.intellij.plugins.haxe.profiler.bridge.hints.HaxeIuPerformanceHints;
import consulo.annotation.component.ExtensionImpl;
import consulo.disposer.Disposable;
import consulo.disposer.Disposer;
import consulo.execution.profiler.ProfilerData;
import consulo.execution.profiler.view.ProfilerDataViewProvider;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.Component;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.ex.awtUnsafe.TargetAWT;
import jakarta.inject.Inject;

/**
 * The Haxe Call Chart tab beside the platform's call-tree views of a Haxe
 * capture. Opening the view is also the capture's "dump opened" moment for
 * the gutter time hints, and closing it the "dump closed" one.
 */
// Consulo: upstream added the tab to IntelliJ's MainCallTreeDataComponent and got the hints'
// open/close events from the PerformanceHintsManagerListener extension point
@ExtensionImpl
public class HaxeCallChartViewProvider implements ProfilerDataViewProvider {

  private final Project project;

  @Inject
  public HaxeCallChartViewProvider(Project project) {
    this.project = project;
  }

  @Override
  public boolean isApplicable(ProfilerData data) {
    HaxeChartedProfilerData charted = HaxeChartedProfilerData.of(data);
    return charted != null && charted.hasChartData();
  }

  @Override
  public LocalizeValue getName() {
    return HaxeProfilerBundle.messageValue("haxe.profiler.callchart.tab");
  }

  @RequiredUIAccess
  @Override
  public Component createView(ProfilerData data, Disposable parentDisposable) {
    HaxeChartedProfilerData charted = HaxeChartedProfilerData.of(data);
    assert charted != null;
    HaxeIuPerformanceHints hints = HaxeIuPerformanceHints.getInstance();
    hints.onProfilerDumpOpen(charted, project, parentDisposable);
    Disposer.register(parentDisposable, () -> hints.onProfilerDumpClosed(project, parentDisposable));
    return TargetAWT.wrap(charted.createCallChart(project, parentDisposable));
  }
}
