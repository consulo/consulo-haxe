package com.intellij.plugins.haxe.v2.buildtools.settings.ui;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.config.sdk.ui.FlexSdkSelector;
import com.intellij.plugins.haxe.config.sdk.ui.HaxeRuntimeSettingsControls;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver.InheritedRuntimeDefaults;
import consulo.disposer.Disposable;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.localize.LocalizeValue;
import consulo.ui.CheckBox;
import consulo.ui.ComboBox;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.LabelStyle;
import consulo.ui.TextAttribute;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.FoldoutLayout;
import consulo.ui.layout.LabeledLayout;
import consulo.ui.layout.VerticalLayout;
import consulo.ui.model.FlatDataModel;
import consulo.ui.model.MutableFlatDataModel;
import consulo.ui.style.ComponentColors;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Panel for Settings | Build Tools | Haxe: SDK selection, the haxelib
 * tool, per-project runtime overrides (over the SDK's runtimes), the
 * compilation server and test options. Free of project service access; the
 * configurable supplies the available SDK names and reads the edited values
 * back.
 * <p>
 * Consulo: Java + Consulo unified UI port of upstream's Kotlin UI DSL panel.
 */
public final class HaxeBuildToolsSettingsPanel {
  /** The "no SDK" item of the SDK combo (SDK names are never empty). */
  private static final String NO_SDK = "";

  private final MutableFlatDataModel<String> mySdkModel;
  private final ComboBox<String> mySdkCombo;
  private final FileChooserTextBoxBuilder.Controller myHaxelibField;
  private final FileChooserTextBoxBuilder.Controller myNekoField;
  private final FileChooserTextBoxBuilder.Controller myHashlinkField;
  private final FileChooserTextBoxBuilder.Controller myNodeField;
  private final FileChooserTextBoxBuilder.Controller myFlashPlayerField;
  private final FlexSdkSelector myFlexSdkSelector;
  private final CheckBox myServerEnabledCheckBox;
  private final TextBox myServerPortField;
  private final TextBox myServerArgumentsField;
  private final CheckBox myLiveTestReportingCheckBox;

  private final Set<String> myKnownSdkNames = new LinkedHashSet<>();
  private final FoldoutLayout myRuntimeOverridesGroup;
  private final Component myMainPanel;

  @RequiredUIAccess
  public HaxeBuildToolsSettingsPanel(Disposable uiDisposable) {
    mySdkModel = FlatDataModel.of(Collections.singletonList(NO_SDK));
    mySdkCombo = ComboBox.create(mySdkModel);
    // the empty item renders the no-SDK placeholder, a name absent from the known SDKs renders red
    // (settings reference an SDK that is no longer configured); the set is read live
    mySdkCombo.setRenderer((presentation, item) -> {
      String sdkName = item.getValue();
      if (sdkName == null || sdkName.isEmpty()) {
        presentation.append(HaxeBundle.messageValue("haxe.build.tools.no.sdk"));
      }
      else {
        presentation.append(LocalizeValue.of(sdkName),
                            myKnownSdkNames.contains(sdkName) ? TextAttribute.REGULAR : TextAttribute.ERROR);
      }
    });

    myHaxelibField = executableField(uiDisposable, "haxe.build.tools.haxelib.chooser.title");
    myNekoField = executableField(uiDisposable, "haxe.build.tools.neko.chooser.title");
    myHashlinkField = executableField(uiDisposable, "haxe.build.tools.hashlink.chooser.title");
    myNodeField = executableField(uiDisposable, "haxe.build.tools.node.chooser.title");
    myFlashPlayerField = executableField(uiDisposable, "haxe.build.tools.flash.player.chooser.title");
    myFlexSdkSelector = new FlexSdkSelector(HaxeBundle.messageValue("haxe.build.tools.flex.sdk.auto"));
    myServerEnabledCheckBox = CheckBox.create(HaxeBundle.messageValue("haxe.build.tools.server.enabled"));
    myServerPortField = TextBox.create();
    myServerArgumentsField = TextBox.create();
    myLiveTestReportingCheckBox = CheckBox.create(HaxeBundle.messageValue("haxe.build.tools.live.test.reporting"));

    myServerEnabledCheckBox.addValueListener(event -> updateServerFieldsEnabled());

    VerticalLayout root = VerticalLayout.create();

    root.add(FormBuilder.create()
               .addLabeled(HaxeBundle.messageValue("haxe.build.tools.sdk"), mySdkCombo)
               .addLabeled(HaxeBundle.messageValue("haxe.build.tools.haxelib.path"),
                           withComment(myHaxelibField.getComponent(), "haxe.build.tools.path.hint"))
               .build());

    VerticalLayout overrides = VerticalLayout.create();
    overrides.add(FormBuilder.create()
                    .addLabeled(HaxeBundle.messageValue("haxe.build.tools.neko.path"), myNekoField.getComponent())
                    .addLabeled(HaxeBundle.messageValue("haxe.build.tools.hashlink.path"), myHashlinkField.getComponent())
                    .addLabeled(HaxeBundle.messageValue("haxe.build.tools.node.path"), myNodeField.getComponent())
                    .addLabeled(HaxeBundle.messageValue("haxe.build.tools.flash.player.path"), myFlashPlayerField.getComponent())
                    .addLabeled(HaxeBundle.messageValue("haxe.build.tools.flex.sdk"), myFlexSdkSelector.getComponent())
                    .build());
    overrides.add(comment("haxe.build.tools.runtime.overrides.hint"));
    myRuntimeOverridesGroup = FoldoutLayout.create(HaxeBundle.messageValue("haxe.build.tools.runtime.overrides"), overrides, false);
    root.add(myRuntimeOverridesGroup);

    VerticalLayout server = VerticalLayout.create();
    server.add(myServerEnabledCheckBox);
    server.add(FormBuilder.create()
                 .addLabeled(HaxeBundle.messageValue("haxe.build.tools.server.port"), myServerPortField)
                 .addLabeled(HaxeBundle.messageValue("haxe.build.tools.server.arguments"),
                             withComment(myServerArgumentsField, "haxe.build.tools.server.hint"))
                 .build());
    root.add(LabeledLayout.create(HaxeBundle.messageValue("haxe.build.tools.server.section"), server));

    VerticalLayout tests = VerticalLayout.create();
    tests.add(myLiveTestReportingCheckBox);
    tests.add(comment("haxe.build.tools.live.test.reporting.hint"));
    root.add(LabeledLayout.create(HaxeBundle.messageValue("haxe.build.tools.tests.section"), tests));

    myMainPanel = root;
  }

  @RequiredUIAccess
  private static FileChooserTextBoxBuilder.Controller executableField(Disposable uiDisposable, String chooserTitleKey) {
    return HaxeRuntimeSettingsControls.executableField(uiDisposable, HaxeBundle.messageValue(chooserTitleKey));
  }

  /** A grayed small hint line, the Consulo stand-in for the UI DSL's comment(). */
  @RequiredUIAccess
  private static Label comment(String key) {
    Label label = Label.create(HaxeBundle.messageValue(key));
    label.addStyle(LabelStyle.FONT_SMALL);
    label.setForegroundColor(ComponentColors.DISABLED_TEXT);
    return label;
  }

  @RequiredUIAccess
  private static Component withComment(Component component, String commentKey) {
    VerticalLayout layout = VerticalLayout.create();
    layout.add(component);
    layout.add(comment(commentKey));
    return layout;
  }

  @RequiredUIAccess
  private void updateServerFieldsEnabled() {
    boolean enabled = myServerEnabledCheckBox.getValueOrError();
    myServerPortField.setEnabled(enabled);
    myServerArgumentsField.setEnabled(enabled);
  }

  public Component getComponent() {
    return myMainPanel;
  }

  /** Activates the inline path warnings until {@code parentDisposable} is disposed. */
  @RequiredUIAccess
  public void registerValidators(Disposable parentDisposable) {
    HaxeRuntimeSettingsControls.warnUnlessFile(myHaxelibField.getComponent(), parentDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myNekoField.getComponent(), "neko", parentDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myHashlinkField.getComponent(), "hl", parentDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myNodeField.getComponent(), "node", parentDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myFlashPlayerField.getComponent(), null, parentDisposable);
  }

  /** Fires on every SDK selection change (including programmatic resets); recompute the inherited defaults there. */
  public void addSdkSelectionListener(Runnable listener) {
    mySdkCombo.addValueListener(event -> listener.run());
  }

  /** Shows what the empty overrides inherit from the selected SDK as grayed placeholder text. */
  @RequiredUIAccess
  public void setInheritedDefaults(InheritedRuntimeDefaults defaults) {
    HaxeRuntimeSettingsControls.setInheritedDefault(myHaxelibField, defaults.haxelib());
    HaxeRuntimeSettingsControls.setInheritedDefault(myNekoField, defaults.neko());
    HaxeRuntimeSettingsControls.setInheritedDefault(myHashlinkField, defaults.hashlink());
    HaxeRuntimeSettingsControls.setInheritedDefault(myNodeField, defaults.node());
    HaxeRuntimeSettingsControls.setInheritedDefault(myFlashPlayerField, defaults.flashPlayer());

    String flexSdkName = defaults.flexSdkName();
    LocalizeValue emptyText = flexSdkName != null
                              ? HaxeBundle.messageValue("haxe.build.tools.flex.sdk.inherited", flexSdkName)
                              : HaxeBundle.messageValue("haxe.build.tools.flex.sdk.auto");
    myFlexSdkSelector.setEmptyText(emptyText);
  }

  @RequiredUIAccess
  public void reset(Set<String> availableSdkNames, @Nullable String selectedSdkName, String haxelibPath) {
    myKnownSdkNames.clear();
    myKnownSdkNames.addAll(availableSdkNames);

    List<String> items = new ArrayList<>();
    items.add(NO_SDK);
    items.addAll(availableSdkNames);
    // Keep a stored-but-missing SDK selectable so applying without touching it does not silently drop it.
    if (selectedSdkName != null && !availableSdkNames.contains(selectedSdkName)) {
      items.add(selectedSdkName);
    }
    mySdkModel.replaceAll(items);
    mySdkCombo.setValue(selectedSdkName == null ? NO_SDK : selectedSdkName);

    myHaxelibField.setValue(haxelibPath);
  }

  @RequiredUIAccess
  public void resetRuntimeOverrides(String nekoPath,
                                    String hashlinkPath,
                                    String nodePath,
                                    String flashPlayerPath,
                                    String flexSdkName) {
    myNekoField.setValue(nekoPath);
    myHashlinkField.setValue(hashlinkPath);
    myNodeField.setValue(nodePath);
    myFlashPlayerField.setValue(flashPlayerPath);
    myFlexSdkSelector.setSelectedName(flexSdkName);

    boolean anyOverride = !nekoPath.isBlank() || !hashlinkPath.isBlank() || !nodePath.isBlank()
                          || !flashPlayerPath.isBlank() || !flexSdkName.isBlank();
    myRuntimeOverridesGroup.setState(anyOverride);
  }

  @RequiredUIAccess
  public void resetServerFields(boolean enabled, int port, String arguments) {
    myServerEnabledCheckBox.setValue(enabled);
    myServerPortField.setValue(port > 0 ? Integer.toString(port) : "");
    myServerArgumentsField.setValue(arguments);
    updateServerFieldsEnabled();
  }

  @RequiredUIAccess
  public void resetLiveTestReporting(boolean enabled) {
    myLiveTestReportingCheckBox.setValue(enabled);
  }

  public boolean isLiveTestReporting() {
    return myLiveTestReportingCheckBox.getValueOrError();
  }

  public boolean isServerEnabled() {
    return myServerEnabledCheckBox.getValueOrError();
  }

  /** 0 when blank or unparsable (= pick a free port automatically). */
  public int getServerPort() {
    try {
      return Math.max(0, Integer.parseInt(text(myServerPortField)));
    }
    catch (NumberFormatException e) {
      return 0;
    }
  }

  public String getServerArguments() {
    return text(myServerArgumentsField);
  }

  public @Nullable String getSelectedSdkName() {
    String value = mySdkCombo.getValue();
    return value == null || value.isEmpty() ? null : value;
  }

  @RequiredUIAccess
  public String getHaxelibPath() {
    return myHaxelibField.getValue().trim();
  }

  @RequiredUIAccess
  public String getNekoPath() {
    return myNekoField.getValue().trim();
  }

  @RequiredUIAccess
  public String getHashlinkPath() {
    return myHashlinkField.getValue().trim();
  }

  @RequiredUIAccess
  public String getNodePath() {
    return myNodeField.getValue().trim();
  }

  @RequiredUIAccess
  public String getFlashPlayerPath() {
    return myFlashPlayerField.getValue().trim();
  }

  public String getFlexSdkName() {
    return myFlexSdkSelector.getSelectedName();
  }

  private static String text(TextBox field) {
    String value = field.getValue();
    return value == null ? "" : value.trim();
  }
}
