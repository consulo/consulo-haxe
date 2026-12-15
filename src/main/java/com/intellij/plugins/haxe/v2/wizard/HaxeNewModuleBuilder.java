package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.module.creation.scratch.NewModuleBuilder;
import consulo.module.creation.scratch.NewModuleContext;
import consulo.module.creation.scratch.NewModuleContextGroup;
import icons.HaxeIcons;

/**
 * The "Haxe" group of the New Project / New Module wizard: one entry per
 * {@link HaxeProjectTemplate}, in template order.
 * <p>
 * Consulo: replaces upstream's "Haxe" language-wizard entry and its
 * "Haxe Template" generator - the HXML template covers the former's
 * Main.hx + build.hxml sample.
 */
@ExtensionImpl(id = "haxe")
public class HaxeNewModuleBuilder implements NewModuleBuilder {
  @Override
  public void setupContext(NewModuleContext context) {
    NewModuleContextGroup group = context.addGroup("haxe", HaxeWizardBundle.messageValue("haxe.wizard.group.name"), HaxeIcons.HAXE_LOGO);
    for (HaxeProjectTemplate template : HaxeProjectTemplate.values()) {
      group.add(template.getDisplayName(), template.getIcon(), template.ordinal(), new HaxeNewModuleBuilderProcessor(template));
    }
  }
}
