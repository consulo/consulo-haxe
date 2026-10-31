package com.intellij.plugins.haxe.ide.refactoring.rename;

import consulo.component.PropertiesComponent;
import com.intellij.plugins.haxe.HaxeRefactoringBundle;
import com.intellij.plugins.haxe.model.HaxePropertyFamily;
import consulo.language.psi.PsiElement;
import consulo.language.editor.refactoring.rename.AutomaticRenamer;
import consulo.language.editor.refactoring.rename.AutomaticRenamerFactory;
import consulo.usage.UsageInfo;

import java.util.Collection;
import consulo.component.PropertiesComponent;
import consulo.annotation.component.ExtensionImpl;

/**
 * The rename dialog's counterpart of {@link HaxePropertyInplaceRenameHandler}:
 * a "Rename property accessors" checkbox in the dialog. Once the new name is
 * confirmed, the platform lists the family's other members
 * ({@link HaxePropertyFamily}) with the names they will take.
 */
@ExtensionImpl
public class HaxePropertyAccessorRenamerFactory implements AutomaticRenamerFactory {
  private static final String ENABLED_KEY = "haxe.rename.property.accessors";

  @Override
  public boolean isApplicable(PsiElement element) {
    return HaxePropertyFamily.isPropertyOrAccessor(element);
  }

  @Override
  public String getOptionName() {
    return HaxeRefactoringBundle.message("rename.property.accessors.option");
  }

  @Override
  public boolean isEnabled() {
    return PropertiesComponent.getInstance().getBoolean(ENABLED_KEY, true);
  }

  @Override
  public void setEnabled(boolean enabled) {
    PropertiesComponent.getInstance().setValue(ENABLED_KEY, enabled, true);
  }

  @Override
  public AutomaticRenamer createRenamer(PsiElement element, String newName, Collection<UsageInfo> usages) {
    return new HaxePropertyAccessorRenamer(element, newName);
  }
}
