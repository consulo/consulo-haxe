package com.intellij.plugins.haxe.v2.testing.run;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeKnownBuildFiles;
import consulo.application.ReadAction;
import consulo.disposer.Disposable;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.execution.configuration.fragment.StandardRunConfigurationFragmentOrder;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.ComboBox;
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.model.MutableFlatDataModel;
import consulo.util.io.PathUtil;
import consulo.util.lang.StringUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Editor for {@link HaxeTestRunConfiguration}: the tests build file (any known
 * build file), the optional test filter pattern (utest's
 * {@code UTEST_PATTERN}, e.g. {@code MathTest.testAddition}) and, for a
 * gutter/context-menu configuration, the read-only selection it runs.
 * <p>
 * Consulo: a run configuration fragment with the unified UI instead of upstream's SettingsEditor.
 */
public final class HaxeTestRunConfigurationEditor implements RunConfigurationFragment<HaxeTestRunConfiguration> {

  @Override
  public String getId() {
    return "haxeTests";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.test.editor.build.file");
  }

  @Override
  public int getOrder() {
    return StandardRunConfigurationFragmentOrder.FIRST;
  }

  @Override
  public boolean isRemovable() {
    return false;
  }

  @RequiredUIAccess
  @Override
  public RunConfigurationFragmentEditor<HaxeTestRunConfiguration> createEditor(Project project, Disposable parent) {
    ComboBox<String> fileCombo = ComboBox.create(new ArrayList<String>());
    fileCombo.setTextRenderer(path -> path == null ? LocalizeValue.empty() : LocalizeValue.of(PathUtil.getFileName(path)));
    TextBox patternField = TextBox.create();
    Label runsValue = Label.create(LocalizeValue.empty());

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeBundle.messageValue("haxe.test.editor.build.file"), fileCombo);
        layout.addLabeled(HaxeBundle.messageValue("haxe.test.editor.pattern"), patternField);
        layout.addLabeled(HaxeBundle.messageValue("haxe.test.editor.runs"), runsValue);
      }

      @RequiredUIAccess
      @Override
      public void reset(HaxeTestRunConfiguration configuration) {
        MutableFlatDataModel<String> model = (MutableFlatDataModel<String>)fileCombo.getDataModel();
        model.removeAll();
        Set<String> paths = collectBuildFilePaths(project);
        String current = configuration.getBuildFilePath();
        if (!StringUtil.isEmptyOrSpaces(current)) {
          paths.add(current);
        }
        paths.forEach(model::add);
        fileCombo.setValue(StringUtil.isEmptyOrSpaces(current) ? null : current);
        patternField.setValue(configuration.getFilterPattern());
        showSelection(configuration);
      }

      /**
       * The suite(s)/test a gutter or context-menu configuration runs. A single
       * TEST run narrows to its method, which the pattern cannot compose with
       * (see {@code HaxeTestCompileArguments}), so the field is disabled there.
       */
      @RequiredUIAccess
      private void showSelection(HaxeTestRunConfiguration configuration) {
        boolean singleRun = configuration.hasSingleRun();
        runsValue.setText(singleRun ? LocalizeValue.of(selectionText(configuration)) : LocalizeValue.empty());
        runsValue.setVisible(singleRun);
        boolean singleTest = !configuration.getTestMethod().isEmpty();
        patternField.setEnabled(!singleTest);
        patternField.setToolTipText(singleTest ? HaxeBundle.messageValue("haxe.test.editor.pattern.unused") : LocalizeValue.empty());
      }

      @RequiredUIAccess
      @Override
      public void apply(HaxeTestRunConfiguration configuration) {
        configuration.setBuildFilePath(fileCombo.getValue());
        configuration.setFilterPattern(StringUtil.notNullize(patternField.getValue()).trim());
        HaxeTestRunConfigurations.resyncCompileStepAsync(configuration);
      }
    };
  }

  /** {@code Class.method} for a single test, else the suite classes. */
  private static String selectionText(HaxeTestRunConfiguration configuration) {
    String suites = String.join(", ", configuration.getTestClasses());
    String method = configuration.getTestMethod();
    return method.isEmpty() ? suites : suites + "." + method;
  }

  /** Every known build file (detected + manually added - hidden), sorted by file name. */
  private static Set<String> collectBuildFilePaths(Project project) {
    // the scan walks module roots - the UI thread has no implicit read access
    List<HaxeBuildFile> known = ReadAction.compute(() -> HaxeKnownBuildFiles.all(project));
    return known.stream()
      .map(buildFile -> buildFile.file().getPath())
      .sorted(Comparator.comparing(PathUtil::getFileName, String.CASE_INSENSITIVE_ORDER))
      .collect(Collectors.toCollection(LinkedHashSet::new));
  }
}
