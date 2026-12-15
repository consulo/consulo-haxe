package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import consulo.localize.LocalizeValue;
import consulo.ui.image.Image;
import icons.HaxeIcons;

import java.util.function.Supplier;

/**
 * The project templates of the "Haxe" group in the New Project / New Module
 * wizard: Empty, HXML, Lime, OpenFL, NME, Haxelib - each with its own form
 * and generation.
 * <p>
 * Consulo: upstream's template switcher (one generator page with a template
 * dropdown) becomes one wizard entry per template.
 */
public enum HaxeProjectTemplate {
  EMPTY("haxe.wizard.template.empty", HaxeIcons.HAXE_LOGO, EmptyTemplateForm::new),
  HXML("haxe.wizard.template.hxml", HaxeIcons.HAXE_LOGO, HxmlTemplateForm::new),
  LIME("haxe.wizard.template.lime", HaxeIcons.LIME_LOGO, () -> new LimeFamilyTemplateForm(LimeFamilyTemplateForm.Flavor.LIME)),
  OPENFL("haxe.wizard.template.openfl", HaxeIcons.OPENFL_LOGO, () -> new LimeFamilyTemplateForm(LimeFamilyTemplateForm.Flavor.OPENFL)),
  NME("haxe.wizard.template.nme", HaxeIcons.NMML_LOGO, () -> new LimeFamilyTemplateForm(LimeFamilyTemplateForm.Flavor.NME)),
  HAXELIB("haxe.wizard.template.haxelib", HaxeIcons.HAXE_LOGO, HaxelibTemplateForm::new);

  private final String myLabelKey;
  private final Image myIcon;
  private final Supplier<HaxeTemplateForm> myFormFactory;

  HaxeProjectTemplate(String labelKey, Image icon, Supplier<HaxeTemplateForm> formFactory) {
    myLabelKey = labelKey;
    myIcon = icon;
    myFormFactory = formFactory;
  }

  public LocalizeValue getDisplayName() {
    return HaxeWizardBundle.messageValue(myLabelKey);
  }

  public Image getIcon() {
    return myIcon;
  }

  /** A fresh form - each wizard run gets its own. */
  public HaxeTemplateForm createForm() {
    return myFormFactory.get();
  }
}
