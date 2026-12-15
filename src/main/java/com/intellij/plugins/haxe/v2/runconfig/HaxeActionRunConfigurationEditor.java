package com.intellij.plugins.haxe.v2.runconfig;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeCompileCommands;
import com.intellij.plugins.haxe.v2.buildtools.HaxeContainers;
import com.intellij.plugins.haxe.v2.buildtools.HaxeKnownBuildFiles;
import consulo.disposer.Disposable;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.execution.configuration.fragment.StandardRunConfigurationFragmentOrder;
import consulo.localize.LocalizeValue;
import consulo.module.Module;
import consulo.module.ModuleManager;
import consulo.project.Project;
import consulo.ui.ComboBox;
import consulo.ui.TextBox;
import consulo.ui.TextBoxWithHistory;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.model.FlatDataModel;
import consulo.ui.model.MutableFlatDataModel;
import consulo.util.io.PathUtil;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Editor for {@link HaxeActionRunConfiguration}: a module filter, the build file
 * (that module's files only), the action to run (the file's defaults plus custom
 * actions) and extra arguments.
 * <p>
 * Consulo: a run configuration fragment in unified UI (upstream: a Swing SettingsEditor
 * with editable combos; HaxeActionComboUtil's action refill lives here now).
 */
public final class HaxeActionRunConfigurationEditor implements RunConfigurationFragment<HaxeActionRunConfiguration> {

  @Override
  public String getId() {
    return "haxeAction";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.action.configuration.name");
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
  public RunConfigurationFragmentEditor<HaxeActionRunConfiguration> createEditor(Project project, Disposable parent) {
    return new Editor(project);
  }

  private static final class Editor implements RunConfigurationFragmentEditor<HaxeActionRunConfiguration> {
    private final Project project;
    private final ComboBox<String> moduleCombo;
    private final MutableFlatDataModel<String> moduleModel;
    private final ComboBox<String> fileCombo;
    private final MutableFlatDataModel<String> fileModel;
    private final TextBoxWithHistory actionField = TextBoxWithHistory.create();
    private final TextBox argumentsField = TextBox.create();
    // the refills below select values programmatically - their listeners must not cascade then
    private boolean refilling;

    @RequiredUIAccess
    Editor(Project project) {
      this.project = project;
      moduleModel = FlatDataModel.of(List.of());
      moduleCombo = ComboBox.create(moduleModel);
      moduleCombo.setTextRenderer(name -> name == null ? LocalizeValue.empty() : LocalizeValue.of(name));
      fileModel = FlatDataModel.of(List.of());
      fileCombo = ComboBox.create(fileModel);
      fileCombo.setTextRenderer(path -> path == null ? LocalizeValue.empty() : LocalizeValue.of(PathUtil.getFileName(path)));
      moduleCombo.addValueListener(event -> {
        if (!refilling) refillFileCombo(null);
      });
      fileCombo.addValueListener(event -> {
        if (!refilling) refillActionNames();
      });
    }

    @RequiredUIAccess
    @Override
    public void addRows(RunConfigurationFragmentLayout layout) {
      layout.addLabeled(HaxeBundle.messageValue("haxe.action.editor.module"), moduleCombo);
      layout.addLabeled(HaxeBundle.messageValue("haxe.action.editor.build.file"), fileCombo);
      layout.addLabeled(HaxeBundle.messageValue("haxe.action.editor.action"), actionField);
      layout.addLabeled(HaxeBundle.messageValue("haxe.action.editor.arguments"), argumentsField);
    }

    @RequiredUIAccess
    @Override
    public void reset(HaxeActionRunConfiguration configuration) {
      refilling = true;
      try {
        List<String> modules = new ArrayList<>();
        Arrays.stream(ModuleManager.getInstance(project).getModules())
          .map(Module::getName)
          .sorted(String.CASE_INSENSITIVE_ORDER)
          .forEach(modules::add);
        moduleModel.replaceAll(modules);

        String owningModule = owningModuleName(configuration.getBuildFilePath());
        if (owningModule != null) {
          moduleCombo.setValue(owningModule);
        }
        else if (!modules.isEmpty()) {
          moduleCombo.setValue(modules.get(0));
        }
      }
      finally {
        refilling = false;
      }

      refillFileCombo(configuration.getBuildFilePath());
      actionField.setValue(configuration.getActionName(), false);
      refillActionNames();
      argumentsField.setValue(configuration.getExtraArguments(), false);
    }

    @RequiredUIAccess
    @Override
    public void apply(HaxeActionRunConfiguration configuration) {
      configuration.setBuildFilePath(fileCombo.getValue());
      configuration.setActionName(StringUtil.notNullize(actionField.getValue()).trim());
      configuration.setExtraArguments(StringUtil.notNullize(argumentsField.getValue()).trim());
    }

    @Nullable
    private String owningModuleName(String buildFilePath) {
      if (buildFilePath.isEmpty()) return null;
      VirtualFile file = LocalFileSystem.getInstance().findFileByPath(buildFilePath);
      if (file == null) return null;
      // module lookup hits the file index - EDT has no implicit read access
      String containerId = HaxeReadActions.compute(() -> HaxeContainers.containerIdFor(project, file));
      return HaxeContainers.isProjectRoot(containerId) ? null : containerId;
    }

    @RequiredUIAccess
    private void refillFileCombo(@Nullable String selectedPath) {
      String previous = selectedPath != null ? selectedPath : fileCombo.getValue();

      String module = moduleCombo.getValue();
      List<String> paths = new ArrayList<>(collectBuildFilePaths(StringUtil.isEmpty(module) ? null : module));
      if (!StringUtil.isEmptyOrSpaces(previous) && !paths.contains(previous)) {
        paths.add(previous);
      }
      refilling = true;
      try {
        fileModel.replaceAll(paths);
        if (!StringUtil.isEmptyOrSpaces(previous)) {
          fileCombo.setValue(previous);
        }
        else if (!paths.isEmpty()) {
          fileCombo.setValue(paths.get(0));
        }
      }
      finally {
        refilling = false;
      }
      refillActionNames();
    }

    /**
     * Offers the chosen build file's available actions, keeping the typed action:
     * an unknown entry stays in the list so a custom action name survives the refill.
     */
    @RequiredUIAccess
    private void refillActionNames() {
      String path = fileCombo.getValue();
      VirtualFile file = StringUtil.isEmptyOrSpaces(path) ? null : LocalFileSystem.getInstance().findFileByPath(path);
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

    /** The chosen module's known build files (detected + manually added - hidden), or every known build file. */
    private Set<String> collectBuildFilePaths(@Nullable String moduleName) {
      // the scan walks module roots - EDT has no implicit read access
      List<HaxeBuildFile> known = HaxeReadActions.compute(() -> knownBuildFiles(moduleName));
      return known.stream()
        .map(buildFile -> buildFile.file().getPath())
        .sorted(Comparator.comparing(PathUtil::getFileName, String.CASE_INSENSITIVE_ORDER))
        .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<HaxeBuildFile> knownBuildFiles(@Nullable String moduleName) {
      if (moduleName == null) return HaxeKnownBuildFiles.all(project);
      Module module = ModuleManager.getInstance(project).findModuleByName(moduleName);
      return module == null ? List.of() : HaxeKnownBuildFiles.forModule(project, module);
    }
  }
}
