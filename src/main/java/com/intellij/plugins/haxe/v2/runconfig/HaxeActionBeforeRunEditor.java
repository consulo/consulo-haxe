package com.intellij.plugins.haxe.v2.runconfig;

import com.intellij.plugins.haxe.v2.testing.run.HaxeTestRunConfiguration;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileScanner;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCompileCommands;
import com.intellij.plugins.haxe.v2.buildtools.HaxeDebugAdditions.Debugger;
import com.intellij.plugins.haxe.v2.runconfig.HaxeActionBeforeRunTaskProvider.Task;
import consulo.disposer.Disposable;
import consulo.execution.configuration.ModuleBasedConfiguration;
import consulo.execution.configuration.RunConfiguration;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.module.Module;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.TextBoxWithHistory;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.style.ComponentColors;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Configures a "Run Haxe action" before-launch step: the build file, the action to
 * run and extra arguments. The debug preview shows the additions of the owning
 * configuration's debugger. Applies to the task on OK.
 * <p>
 * Consulo: a before-run fragment editor in unified UI, hosted by the platform's
 * dialog (upstream's HaxeActionBeforeRunDialog with its .form).
 * A test configuration's step is derived from its tests file and filter: the
 * editor shows it read-only with a note, an edit would be resynced away.
 */
final class HaxeActionBeforeRunEditor implements RunConfigurationFragmentEditor<Task> {

  private final Project project;
  private final RunConfiguration configuration;
  private final Debugger debugger;

  private final FileChooserTextBoxBuilder.Controller fileField;
  private final TextBoxWithHistory actionField;
  private final TextBox argumentsField;
  private final CheckBox injectDebugCheckBox;
  private final Label injectDebugPreview;
  private final boolean derived;

  @RequiredUIAccess
  HaxeActionBeforeRunEditor(RunConfiguration configuration, Debugger debugger, Disposable parent) {
    this.project = configuration.getProject();
    this.configuration = configuration;
    this.debugger = debugger;

    // Consulo: the chooser offers only files a build file can be (hxml, project.xml, ...)
    FileChooserDescriptor descriptor = FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor()
      .withFileFilter(file -> HaxeBuildFileScanner.hasBuildFileExtension(file.getName()))
      .withTitle(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.build.file.chooser"));
    fileField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(descriptor)
      .uiDisposable(parent)
      .build();
    // build file paths are long - default the dialog to a comfortable width
    fileField.getComponent().setVisibleLength(45);
    fileField.getComponent().addValueListener(event -> {
      refillActionNames();
      refreshDebugPreview();
    });

    actionField = TextBoxWithHistory.create();
    argumentsField = TextBox.create();
    injectDebugCheckBox = CheckBox.create(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.inject.debug"));
    injectDebugPreview = Label.create();
    injectDebugPreview.setForegroundColor(ComponentColors.DISABLED_TEXT);
    derived = configuration instanceof HaxeTestRunConfiguration;
    if (derived) {
      fileField.getComponent().setEnabled(false);
      actionField.setEnabled(false);
      argumentsField.setEnabled(false);
      injectDebugCheckBox.setEnabled(false);
    }
  }

  @RequiredUIAccess
  @Override
  public void addRows(RunConfigurationFragmentLayout layout) {
    layout.addLabeled(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.build.file"), fileField.getComponent());
    layout.addLabeled(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.action"), actionField);
    layout.addLabeled(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.arguments"), argumentsField);
    layout.addUnlabeled(injectDebugCheckBox);
    layout.addUnlabeled(injectDebugPreview);
    if (derived) {
      layout.addUnlabeled(Label.create(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.derived")));
    }
  }

  @RequiredUIAccess
  @Override
  public void reset(Task task) {
    String buildFilePath = task.getBuildFilePath();
    if (buildFilePath.isEmpty()) {
      // Consulo: a new step starts on the configuration's first build file
      buildFilePath = StringUtil.notNullize(firstBuildFilePath());
    }
    fileField.setValue(buildFilePath, false);
    actionField.setValue(task.getActionName(), false);
    refillActionNames();
    argumentsField.setValue(task.getExtraArguments(), false);
    injectDebugCheckBox.setValue(task.isInjectDebugArguments(), false);
    refreshDebugPreview();
  }

  @RequiredUIAccess
  @Override
  public void apply(Task task) {
    if (derived) return;
    task.setBuildFilePath(currentBuildFilePath());
    task.setActionName(StringUtil.notNullize(actionField.getValue()).trim());
    task.setExtraArguments(StringUtil.notNullize(argumentsField.getValue()).trim());
    task.setInjectDebugArguments(injectDebugCheckBox.getValueOrError());
  }

  private String currentBuildFilePath() {
    return StringUtil.notNullize(fileField.getValue()).trim();
  }

  /** The first build file the scanner finds for the configuration's module, else in the project root; null when there is none. */
  @Nullable
  private String firstBuildFilePath() {
    Module module = configuration instanceof ModuleBasedConfiguration<?> moduleBased
                    ? moduleBased.getConfigurationModule().getModule()
                    : null;
    List<HaxeBuildFile> buildFiles = HaxeReadActions.compute(
      () -> module != null ? HaxeBuildFileScanner.scan(module) : HaxeBuildFileScanner.scanProjectRoot(project));
    return buildFiles.isEmpty() ? null : buildFiles.get(0).file().getPath();
  }

  /** The file's debug additions (from its type, selected target and the debugger), or null without a file. */
  @Nullable
  private List<String> debugAdditionsFor(String path) {
    if (path.isEmpty()) return null;
    return HaxeActionBeforeRunTaskProvider.debugAdditions(project, path, debugger);
  }

  /** Shows the exact arguments a Debug launch would append for the chosen file's target and the debugger. */
  @RequiredUIAccess
  private void refreshDebugPreview() {
    List<String> additions = debugAdditionsFor(currentBuildFilePath());
    boolean hasAdditions = additions != null && !additions.isEmpty();
    if (hasAdditions) {
      injectDebugPreview.setText(
        HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.inject.debug.preview", String.join(" ", additions)));
    }
    else {
      injectDebugPreview.setText(HaxeDebuggerBundle.messageValue("haxe.before.run.dialog.inject.debug.none"));
    }
    injectDebugCheckBox.setEnabled(hasAdditions && !derived);
  }

  /**
   * Offers the chosen build file's available actions, keeping the typed action:
   * an unknown entry stays in the list so a custom action name survives the refill.
   * Consulo: upstream's HaxeActionComboUtil refilled an editable Swing combo.
   */
  @RequiredUIAccess
  private void refillActionNames() {
    String path = currentBuildFilePath();
    VirtualFile file = path.isEmpty() ? null : LocalFileSystem.getInstance().findFileByPath(path);
    List<String> names = new ArrayList<>();
    if (file != null && file.isValid()) {
      // type detection may sniff file content - EDT has no implicit read access
      names.addAll(HaxeReadActions.compute(() -> HaxeCompileCommands.availableActionNames(project, file)));
    }
    String previous = StringUtil.notNullize(actionField.getValue()).trim();
    if (!previous.isEmpty() && !names.contains(previous)) {
      names.add(previous);
    }
    actionField.setHistory(names);
  }
}
