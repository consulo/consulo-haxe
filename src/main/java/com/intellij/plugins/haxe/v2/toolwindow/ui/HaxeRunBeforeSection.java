package com.intellij.plugins.haxe.v2.toolwindow.ui;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeActionReferences.Location;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeCustomActionsStore.ActionReference;
import com.intellij.plugins.haxe.v2.toolwindow.tree.HaxeActionIcons;
import consulo.application.AllIcons;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.ex.awt.AnActionButton;
import consulo.ui.ex.awt.CollectionListModel;
import consulo.ui.ex.awt.ColoredListCellRenderer;
import consulo.ui.ex.awt.JBList;
import consulo.ui.ex.awt.JBUI;
import consulo.ui.ex.awt.Messages;
import consulo.ui.ex.awt.ToolbarDecorator;
import consulo.ui.ex.popup.BaseListPopupStep;
import consulo.ui.ex.popup.JBPopupFactory;
import consulo.ui.ex.popup.ListSeparator;
import consulo.ui.ex.popup.PopupStep;
import consulo.ui.image.Image;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The "Run before" part of the custom action dialog: the actions that run
 * first, in order, from this build file or any other; a failure stops the
 * rest and the action itself. The + popup lists the file's own actions, then
 * one entry per module, which opens its build files and then their actions.
 * <p>
 * {@code candidates} offers every action but the edited one (by the name the
 * dialog currently shows); {@code refusal} says why a pick cannot run first (it
 * would loop), shown instead of adding it; {@code label} is a reference's text;
 * {@code missing} tells whether a reference names nothing any more; {@code location}
 * finds another build file's module and path. {@code label} and {@code missing} look
 * the build file up, so they are asked once per reference, when it enters
 * the list, never while painting.
 */
// Consulo: Java translation of the upstream Kotlin; Swing with a hideable titled group
// instead of the Kotlin UI DSL's collapsible group
public final class HaxeRunBeforeSection {
  private final Function<String, List<ActionReference>> candidates;
  private final Function<ActionReference, String> label;
  private final Function<ActionReference, Boolean> missing;
  private final Function<String, @Nullable Location> location;
  private final BiFunction<String, ActionReference, @Nullable String> refusal;

  private final CollectionListModel<ActionReference> model;
  private final JBList<ActionReference> list;
  private final JPanel decorated;
  /** What each reference's row shows, read once per reference. */
  private final Map<ActionReference, Row> rows = new HashMap<>();

  /** The edited action's name as the dialog currently shows it; the candidates leave it and its users out. */
  private Supplier<String> currentName = () -> "";

  private final JPanel component;

  public HaxeRunBeforeSection(Function<String, List<ActionReference>> candidates,
                              Function<ActionReference, String> label,
                              Function<ActionReference, Boolean> missing,
                              Function<String, @Nullable Location> location,
                              BiFunction<String, ActionReference, @Nullable String> refusal,
                              List<ActionReference> initial) {
    this.candidates = candidates;
    this.label = label;
    this.missing = missing;
    this.location = location;
    this.refusal = refusal;
    this.model = new CollectionListModel<>(initial);
    this.list = new JBList<>(model);

    for (ActionReference reference : initial) {
      rows.put(reference, row(reference));
    }
    list.getEmptyText().setText(HaxeBundle.message("haxe.custom.action.dialog.run.before.empty"));
    list.setCellRenderer(new ColoredListCellRenderer<>() {
      @Override
      protected void customizeCellRenderer(JList<? extends ActionReference> jList,
                                           ActionReference value,
                                           int index,
                                           boolean selected,
                                           boolean hasFocus) {
        Row row = rows.get(value);
        setIcon(row.icon());
        append(row.text());
      }
    });
    decorated = ToolbarDecorator.createDecorator(list)
      .setAddAction(this::chooseAction)
      .createPanel();
    JPanel inner = new JPanel(new BorderLayout(0, JBUI.scale(4)));
    inner.add(decorated, BorderLayout.CENTER);
    inner.add(HaxeLaunchSection.hint(HaxeBundle.message("haxe.custom.action.dialog.run.before.hint")), BorderLayout.SOUTH);
    // a list in use opens
    component = HaxeLaunchSection.collapsible(HaxeBundle.message("haxe.custom.action.dialog.run.before.section"), inner,
                                              !initial.isEmpty());
  }

  public JComponent getComponent() {
    return component;
  }

  public Supplier<String> getCurrentName() {
    return currentName;
  }

  public void setCurrentName(Supplier<String> currentName) {
    this.currentName = currentName;
  }

  /** The actions to run first, in order. */
  public List<ActionReference> actions() {
    return List.copyOf(model.getItems());
  }

  private void add(ActionReference reference) {
    String message = refusal.apply(currentName.get(), reference);
    if (message == null) {
      rows.put(reference, row(reference));
      model.add(reference);
    }
    else {
      Messages.showWarningDialog(list, message, HaxeBundle.message("haxe.custom.action.dialog.run.before.add"));
    }
  }

  private void chooseAction(AnActionButton button) {
    List<ActionReference> offered = candidates.apply(currentName.get()).stream()
      .filter(reference -> !model.getItems().contains(reference))
      .toList();
    if (offered.isEmpty()) return;
    ChoiceStep step = new ChoiceStep(HaxeBundle.message("haxe.custom.action.dialog.run.before.add"), choices(offered));
    JBPopupFactory.getInstance()
      .createListPopup(step)
      .showUnderneathOf(decorated);
  }

  /** The own file's actions, then a group per module of the other build files, in the order offered. */
  private List<Choice> choices(List<ActionReference> offered) {
    Map<ActionReference, @Nullable Location> located = new LinkedHashMap<>();
    for (ActionReference reference : offered) {
      String buildFile = reference.buildFile();
      located.put(reference, buildFile == null ? null : location.apply(buildFile));
    }
    List<Choice> result = new ArrayList<>();
    Map<String, List<ActionReference>> byModule = new LinkedHashMap<>();
    for (ActionReference reference : offered) {
      Location where = located.get(reference);
      if (where == null) {
        result.add(new ActionChoice(reference));
      }
      else {
        byModule.computeIfAbsent(where.module(), key -> new ArrayList<>()).add(reference);
      }
    }
    byModule.forEach((module, references) ->
                       result.add(new GroupChoice(module, AllIcons.Nodes.Module, fileChoices(references, located))));
    return result;
  }

  /** A group per build file of one module, holding its actions. */
  private List<Choice> fileChoices(List<ActionReference> references, Map<ActionReference, @Nullable Location> located) {
    Map<Location, List<ActionReference>> byLocation = new LinkedHashMap<>();
    for (ActionReference reference : references) {
      byLocation.computeIfAbsent(located.get(reference), key -> new ArrayList<>()).add(reference);
    }
    List<Choice> result = new ArrayList<>();
    byLocation.forEach((where, actions) -> result.add(
      new GroupChoice(where.path(), fileIcon(where), actions.stream().<Choice>map(ActionChoice::new).toList())));
    return result;
  }

  private static Image fileIcon(Location location) {
    return location.type() != null ? location.type().getIcon() : PlatformIconGroup.filetypesAny_type();
  }

  private Row row(ActionReference reference) {
    String text = label.apply(reference);
    if (missing.apply(reference)) {
      return new Row(AllIcons.General.Error, HaxeBundle.message("haxe.action.reference.missing", text));
    }
    return new Row(HaxeActionIcons.forAction(reference.action()), text);
  }

  /** A reference's list row: a marked label when it names nothing any more. */
  private record Row(Image icon, String text) {
  }

  /** A row of the + popup: an action to add, or a module or build file that opens the next level. */
  private sealed interface Choice permits ActionChoice, GroupChoice {
    String text();
  }

  private record ActionChoice(ActionReference reference) implements Choice {
    @Override
    public String text() {
      return reference.action();
    }
  }

  private record GroupChoice(String text, Image icon, List<Choice> children) implements Choice {
  }

  private final class ChoiceStep extends BaseListPopupStep<Choice> {
    private final List<Choice> choices;

    ChoiceStep(@Nullable String title, List<Choice> choices) {
      super(title, choices);
      this.choices = choices;
    }

    @Override
    public String getTextFor(Choice value) {
      return value.text();
    }

    @Override
    public Image getIconFor(Choice value) {
      return switch (value) {
        case GroupChoice group -> group.icon();
        case ActionChoice action -> HaxeActionIcons.forAction(action.text());
      };
    }

    @Override
    public boolean hasSubstep(Choice selectedValue) {
      return selectedValue instanceof GroupChoice;
    }

    @Override
    public boolean isSpeedSearchEnabled() {
      return true;
    }

    // a line between the own file's actions and the first module
    @Override
    public @Nullable ListSeparator getSeparatorAbove(Choice value) {
      boolean firstGroup = value instanceof GroupChoice
                           && choices.getFirst() instanceof ActionChoice
                           && choices.stream().filter(choice -> choice instanceof GroupChoice).findFirst().orElse(null) == value;
      return firstGroup ? new ListSeparator() : null;
    }

    @Override
    public @Nullable PopupStep<?> onChosen(Choice selectedValue, boolean finalChoice) {
      return switch (selectedValue) {
        case GroupChoice group -> new ChoiceStep(null, group.children());
        case ActionChoice action -> doFinalStep(() -> add(action.reference()));
      };
    }
  }
}
