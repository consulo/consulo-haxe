package com.intellij.plugins.haxe.v2.toolwindow.ui;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.ui.HaxeDialogHints;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeCustomActionsStore.Launch;
import com.intellij.plugins.haxe.v2.runconfig.HaxeLaunchKind;
import com.intellij.plugins.haxe.v2.runconfig.HaxeLaunchKind.Parameter;
import consulo.application.AllIcons;
import consulo.execution.ProgramRunnerUtil;
import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.fileChooser.FileChooser;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.project.Project;
import consulo.ui.UIAccess;
import consulo.ui.ex.awt.ColoredListCellRenderer;
import consulo.ui.ex.awt.ComboBox;
import consulo.ui.ex.awt.FormBuilder;
import consulo.ui.ex.awt.HideableDecorator;
import consulo.ui.ex.awt.JBCheckBox;
import consulo.ui.ex.awt.JBTextField;
import consulo.ui.ex.awt.JBUI;
import consulo.ui.ex.awt.SimpleListCellRenderer;
import consulo.ui.ex.awt.TextFieldWithBrowseButton;
import consulo.ui.image.Image;
import consulo.util.io.FileUtil;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.awt.BorderLayout;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The launch part of the custom action dialog: two collapsed groups, at most
 * one of them in use; choosing in one resets the other.
 * "Create run configuration" picks the Haxe kind that launches the build's
 * output and shows the kind's parameters, each with the build file's default
 * as empty text; a blank field keeps following that default.
 * "Run existing configuration" picks a configuration of any type; the
 * action's command becomes its build step.
 * A file parameter browses with a file-or-folder chooser: the artifact usually
 * does not exist before the first build, so choosing a folder keeps the
 * field's file name. A directory parameter browses with a folder chooser.
 */
// Consulo: Java translation of the upstream Kotlin; Swing with hideable titled groups and
// rows shown per the selection instead of the Kotlin UI DSL's collapsible groups and visibleIf
public final class HaxeLaunchSection {
  /** An entry of the existing-configuration combo; {@code icon} is null when the stored name matches no configuration. */
  private record ConfigurationChoice(String name, @Nullable Image icon) {
  }

  private final Project project;
  private final Function<HaxeLaunchKind, Map<Parameter, String>> defaults;

  private final ComboBox<@Nullable HaxeLaunchKind> kindCombo = new ComboBox<>(new DefaultComboBoxModel<>(kindChoices()));
  private final Map<Parameter, JBTextField> fields = new EnumMap<>(Parameter.class);
  private final Map<Parameter, JComponent> editors = new EnumMap<>(Parameter.class);
  private final Map<Parameter, List<JComponent>> parameterRows = new EnumMap<>(Parameter.class);
  private final JBCheckBox createDebugArguments =
    new JBCheckBox(HaxeBundle.message("haxe.custom.action.dialog.launch.debug.arguments"), true);
  private final ComboBox<@Nullable ConfigurationChoice> configurationCombo;
  private final JBCheckBox existingDebugArguments =
    new JBCheckBox(HaxeBundle.message("haxe.custom.action.dialog.launch.debug.arguments"), true);

  private final JPanel component;

  public HaxeLaunchSection(Project project, Function<HaxeLaunchKind, Map<Parameter, String>> defaults, @Nullable Launch initial) {
    this.project = project;
    this.defaults = defaults;
    this.configurationCombo = new ComboBox<>(new DefaultComboBoxModel<>(configurationChoices(initial)));

    kindCombo.setRenderer(SimpleListCellRenderer.<@Nullable HaxeLaunchKind>create(
      HaxeBundle.message("haxe.custom.action.dialog.launch.none"), HaxeLaunchKind::displayName));
    // the run dropdown's look: the configuration's icon (temporary badge included) before its name
    configurationCombo.setRenderer(new ColoredListCellRenderer<>() {
      @Override
      protected void customizeCellRenderer(JList<? extends @Nullable ConfigurationChoice> list,
                                           @Nullable ConfigurationChoice choice,
                                           int index,
                                           boolean selected,
                                           boolean hasFocus) {
        Image icon = choice == null ? null : choice.icon() != null ? choice.icon() : AllIcons.Actions.Help;
        setIcon(icon);
        append(choiceText(choice));
      }
    });
    for (Parameter parameter : Parameter.values()) {
      JBTextField field = new JBTextField();
      fields.put(parameter, field);
      editors.put(parameter, editorFor(parameter, field));
    }

    FormBuilder create = FormBuilder.createFormBuilder()
      .addLabeledComponent(HaxeBundle.message("haxe.custom.action.dialog.launch.type"), kindCombo);
    for (Parameter parameter : Parameter.values()) {
      JLabel label = new JLabel(parameter.label());
      JComponent editor = editors.get(parameter);
      create.addLabeledComponent(label, editor);
      parameterRows.put(parameter, List.of(label, editor));
    }
    create.addComponent(createDebugArguments)
      .addComponent(hint(HaxeBundle.message("haxe.custom.action.dialog.launch.hint")));
    FormBuilder existing = FormBuilder.createFormBuilder()
      .addLabeledComponent(HaxeBundle.message("haxe.custom.action.dialog.existing.configuration"), configurationCombo)
      .addComponent(existingDebugArguments)
      .addComponent(hint(HaxeBundle.message("haxe.custom.action.dialog.existing.hint")));

    // the group in use opens, the other stays folded
    JPanel groups = new JPanel(new BorderLayout());
    groups.add(collapsible(HaxeBundle.message("haxe.custom.action.dialog.launch.section"), create.getPanel(),
                           initial instanceof Launch.Create), BorderLayout.NORTH);
    groups.add(collapsible(HaxeBundle.message("haxe.custom.action.dialog.existing.section"), existing.getPanel(),
                           initial instanceof Launch.Existing), BorderLayout.SOUTH);
    component = groups;

    switch (initial) {
      case Launch.Create launch -> {
        kindCombo.setSelectedItem(HaxeLaunchKind.byId(launch.kindId()));
        Parameter.fromKeys(launch.parameters()).forEach((parameter, value) -> fields.get(parameter).setText(value));
        createDebugArguments.setSelected(launch.injectDebugArguments());
      }
      case Launch.Existing launch -> {
        configurationCombo.setSelectedItem(choiceNamed(launch.configurationName()));
        existingDebugArguments.setSelected(launch.injectDebugArguments());
      }
      case null -> {
      }
    }
    // either/or: picking in one group clears the other
    kindCombo.addActionListener(e -> {
      if (kindCombo.getSelectedItem() != null) configurationCombo.setSelectedItem(null);
      refreshDefaults();
      refreshVisibility();
    });
    configurationCombo.addActionListener(e -> {
      if (configurationCombo.getSelectedItem() != null) kindCombo.setSelectedItem(null);
      refreshVisibility();
    });
    refreshDefaults();
    refreshVisibility();
  }

  public JComponent getComponent() {
    return component;
  }

  /** The edited launch, or null for a plain action. Only typed parameter values are kept: a blank field means the default. */
  @Nullable
  public Launch launch() {
    if (configurationCombo.getSelectedItem() instanceof ConfigurationChoice configuration) {
      return new Launch.Existing(configuration.name(), existingDebugArguments.isSelected());
    }
    if (!(kindCombo.getSelectedItem() instanceof HaxeLaunchKind kind)) return null;
    Map<Parameter, String> typed = new EnumMap<>(Parameter.class);
    for (Parameter parameter : kind.parameters()) {
      String text = fields.get(parameter).getText().trim();
      if (!text.isEmpty()) typed.put(parameter, text);
    }
    return new Launch.Create(kind.name(), Parameter.toKeys(typed), createDebugArguments.isSelected());
  }

  /** A titled group that folds; {@code expanded} decides its first state. Shared with the run-before section. */
  static JPanel collapsible(String title, JComponent content, boolean expanded) {
    JPanel panel = new JPanel(new BorderLayout());
    HideableDecorator decorator = new HideableDecorator(panel, title, true);
    decorator.setContentComponent(content);
    decorator.setOn(expanded);
    return panel;
  }

  /** The gray wrapping hint under a group's rows. Shared with the run-before section. */
  static JComponent hint(String text) {
    JTextPane hint = new JTextPane();
    hint.setEditable(false);
    hint.setOpaque(false);
    HaxeDialogHints.style(hint);
    hint.setText(text);
    HaxeDialogHints.fitHeight(hint, JBUI.scale(480));
    return hint;
  }

  /** Shows the selected kind's parameter rows and each group's debug toggle only while something is chosen there. */
  private void refreshVisibility() {
    HaxeLaunchKind kind = kindCombo.getSelectedItem() instanceof HaxeLaunchKind selected ? selected : null;
    parameterRows.forEach((parameter, row) -> {
      boolean visible = kind != null && kind.parameters().contains(parameter);
      row.forEach(rowComponent -> rowComponent.setVisible(visible));
    });
    createDebugArguments.setVisible(kind != null);
    existingDebugArguments.setVisible(configurationCombo.getSelectedItem() != null);
  }

  private JComponent editorFor(Parameter parameter, JBTextField field) {
    return switch (parameter.shape()) {
      case TEXT -> field;
      case DIRECTORY -> {
        TextFieldWithBrowseButton editor = new TextFieldWithBrowseButton(field);
        FileChooserDescriptor descriptor = FileChooserDescriptorFactory.createSingleFolderDescriptor().withTitle(titleOf(parameter));
        editor.addActionListener(e -> browse(descriptor, field, false));
        yield editor;
      }
      case FILE -> {
        TextFieldWithBrowseButton editor = new TextFieldWithBrowseButton(field);
        FileChooserDescriptor descriptor = FileChooserDescriptorFactory.createSingleFileOrFolderDescriptor()
          .withTitle(titleOf(parameter))
          .withDescription(HaxeBundle.message("haxe.custom.action.dialog.launch.browse.file"));
        editor.addActionListener(e -> browse(descriptor, field, true));
        yield editor;
      }
    };
  }

  /**
   * Opens where the field points, or where its default does while it is blank;
   * for a file parameter a chosen folder keeps the field's file name, so an
   * artifact the build has not written yet can still be pointed at.
   * Consulo: the chooser is asynchronous (upstream: a TextBrowseFolderListener subclass).
   */
  private void browse(FileChooserDescriptor descriptor, JBTextField field, boolean keepFileName) {
    String current = componentText(field);
    UIAccess uiAccess = UIAccess.current();
    FileChooser.chooseFile(descriptor, project, existingAncestor(current)).whenCompleteAsync((chosen, error) -> {
      if (chosen != null) field.setText(resultingText(chosen, current, keepFileName));
    }, uiAccess);
  }

  private static String componentText(JBTextField field) {
    String text = field.getText().trim();
    return text.isEmpty() ? field.getEmptyText().getText() : text;
  }

  private static String resultingText(VirtualFile chosenFile, String typedText, boolean keepFileName) {
    String path = FileUtil.toSystemDependentName(chosenFile.getPath());
    if (!keepFileName || !chosenFile.isDirectory()) return path;
    Path typed = pathOf(typedText);
    Path name = typed == null ? null : typed.getFileName();
    if (name == null) return path;
    return Path.of(path, name.toString()).toString();
  }

  /** The nearest existing file or folder on the text's path, where the chooser opens. */
  @Nullable
  private static VirtualFile existingAncestor(String text) {
    Path path = pathOf(text);
    if (path == null || !path.isAbsolute()) return null;
    while (path != null && !Files.exists(path)) {
      path = path.getParent();
    }
    return path == null ? null : LocalFileSystem.getInstance().findFileByNioFile(path);
  }

  private void refreshDefaults() {
    HaxeLaunchKind kind = kindCombo.getSelectedItem() instanceof HaxeLaunchKind selected ? selected : null;
    Map<Parameter, String> values = kind == null ? Map.of() : defaults.apply(kind);
    fields.forEach((parameter, field) -> field.getEmptyText().setText(values.getOrDefault(parameter, "")));
  }

  /** "None" first, then every registered configuration; a stored name no configuration carries is listed as not found. */
  private ConfigurationChoice[] configurationChoices(@Nullable Launch initial) {
    List<ConfigurationChoice> registered = new ArrayList<>();
    for (RunnerAndConfigurationSettings settings : RunManager.getInstance(project).getAllSettings()) {
      registered.add(new ConfigurationChoice(settings.getName(), ProgramRunnerUtil.getConfigurationIcon(settings, false)));
    }
    registered.sort(Comparator.comparing(choice -> StringUtil.toLowerCase(choice.name())));
    List<@Nullable ConfigurationChoice> choices = new ArrayList<>();
    choices.add(null);
    if (initial instanceof Launch.Existing existing
        && registered.stream().noneMatch(choice -> choice.name().equals(existing.configurationName()))) {
      choices.add(new ConfigurationChoice(existing.configurationName(), null));
    }
    choices.addAll(registered);
    return choices.toArray(new ConfigurationChoice[0]);
  }

  @Nullable
  private ConfigurationChoice choiceNamed(String name) {
    ComboBoxModel<@Nullable ConfigurationChoice> model = configurationCombo.getModel();
    for (int i = 0; i < model.getSize(); i++) {
      ConfigurationChoice choice = model.getElementAt(i);
      if (choice != null && choice.name().equals(name)) return choice;
    }
    return null;
  }

  private static String choiceText(@Nullable ConfigurationChoice choice) {
    if (choice == null) return HaxeBundle.message("haxe.custom.action.dialog.existing.none");
    if (choice.icon() == null) return HaxeBundle.message("haxe.custom.action.dialog.existing.missing", choice.name());
    return choice.name();
  }

  /** "None" first, then every kind a custom action may declare. */
  private static HaxeLaunchKind[] kindChoices() {
    List<@Nullable HaxeLaunchKind> choices = new ArrayList<>();
    choices.add(null);
    choices.addAll(HaxeLaunchKind.customizable());
    return choices.toArray(new HaxeLaunchKind[0]);
  }

  /** The field's label without its trailing colon, as a dialog title. */
  private static String titleOf(Parameter parameter) {
    return StringUtil.trimEnd(parameter.label(), ":");
  }

  @Nullable
  private static Path pathOf(String text) {
    try {
      return text.isEmpty() ? null : Path.of(text);
    }
    catch (InvalidPathException e) {
      return null;
    }
  }
}
