package com.intellij.plugins.haxe.config.sdk.ui;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.content.bundle.Sdk;
import consulo.content.bundle.SdkTable;
import consulo.content.bundle.SdkType;
import consulo.content.bundle.SdkTypeId;
import consulo.localize.LocalizeValue;
import consulo.ui.ComboBox;
import consulo.ui.TextAttribute;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.model.FlatDataModel;
import consulo.ui.model.MutableFlatDataModel;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * A Flex/AIR SDK selector: entries come from the IDE's SDK table, matched by
 * type id so this control never depends on an (optional) Flash plugin's
 * classes. Entries render with their SDK type's icon; a stored name whose
 * entry is gone stays visible in red instead of being silently dropped. The
 * empty first item means "not set" and renders as the empty text; without any
 * matching entry the combo is disabled with a tooltip explaining where the
 * entries come from.
 * <p>
 * Consulo: upstream's browse button opening the platform SDK editor is not ported.
 */
public final class FlexSdkSelector {
  /** The "not set" item (SDK names are never empty). */
  private static final String NOT_SET = "";

  private final MutableFlatDataModel<String> myModel;
  private final ComboBox<String> myCombo;

  /** With the run-configuration editors' shared placeholder: the Flex SDK inherited from the Haxe SDK/runtimes chain. */
  @RequiredUIAccess
  public FlexSdkSelector() {
    this(HaxeDebuggerBundle.messageValue("flash.runner.editor.flex.sdk.from.haxe.sdk"));
  }

  @RequiredUIAccess
  public FlexSdkSelector(LocalizeValue emptyText) {
    myModel = FlatDataModel.of(Collections.singletonList(NOT_SET));
    myCombo = ComboBox.create(myModel);
    setEmptyText(emptyText);
    reload(null);
  }

  public ComboBox<String> getComponent() {
    return myCombo;
  }

  /** What the "not set" item reads as (panels showing an inherited value update it live). */
  @RequiredUIAccess
  public void setEmptyText(LocalizeValue emptyText) {
    myCombo.setRenderer((presentation, item) -> {
      String value = item.getValue();
      if (value == null || value.isEmpty()) {
        presentation.append(emptyText);
        return;
      }
      Sdk sdk = SdkTable.getInstance().findSdk(value);
      if (sdk == null) {
        presentation.append(LocalizeValue.of(value), TextAttribute.ERROR);
      }
      else {
        if (sdk.getSdkType() instanceof SdkType sdkType) {
          presentation.withIcon(sdkType.getIcon());
        }
        presentation.append(LocalizeValue.of(value));
      }
    });
  }

  /** Selects the stored name (reloading the entries first, so late-added SDKs appear); empty means "not set". */
  @RequiredUIAccess
  public void setSelectedName(String name) {
    reload(name.isEmpty() ? null : name);
  }

  public String getSelectedName() {
    String value = myCombo.getValue();
    return value == null ? "" : value;
  }

  @RequiredUIAccess
  private void reload(@Nullable String select) {
    List<String> names = new ArrayList<>();
    names.add(NOT_SET);
    for (Sdk sdk : SdkTable.getInstance().getAllSdks()) {
      if (isFlexSdk(sdk)) {
        names.add(sdk.getName());
      }
    }
    if (select != null && !names.contains(select)) {
      names.add(select); // renders red: the entry is gone
    }
    boolean hasEntries = names.size() > 1;
    myModel.replaceAll(names);
    myCombo.setValue(select == null ? NOT_SET : select);
    myCombo.setEnabled(hasEntries);
    if (hasEntries) {
      myCombo.setToolTip(null);
    }
    else {
      myCombo.setToolTipText(HaxeBundle.messageValue("flex.sdk.none"));
    }
  }

  private static boolean isFlexSdk(Sdk sdk) {
    SdkTypeId type = sdk.getSdkType();
    return type.getId().toLowerCase(Locale.ROOT).contains("flex");
  }
}
