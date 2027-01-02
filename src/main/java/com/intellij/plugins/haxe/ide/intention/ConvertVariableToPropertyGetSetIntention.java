package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.editor.intention.IntentionExample;
import consulo.localize.LocalizeValue;

import java.util.List;

public class ConvertVariableToPropertyGetSetIntention extends ConvertVariableToPropertyIntentionBase {
  @Override
  public String getId() {
    return "haxe.ConvertVariableToPropertyGetSetIntention";
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public LocalizeValue[] getGroupPath() {
    return new LocalizeValue[0];
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeLocalize.intentionConvertVariableToPropertyGetSetDescription();
  }

  @Override
  public List<IntentionExample> getExamples() {
    return List.of(new IntentionExample(
      HaxeFileType.INSTANCE,
      HaxeLocalize.intentionConvertVariableToPropertyGetSetBefore(),
      HaxeLocalize.intentionConvertVariableToPropertyGetSetAfter()
    ));
  }

  public String getFamilyName() {
    return HaxeBundle.message("haxe.quickfix.var.to.property");
  }

  @Override
  public LocalizeValue getName() {
    return HaxeBundle.messageValue("haxe.quickfix.var.to.property.getset");
  }


  protected String getPropertyElementString() {
    return "var tmp (get, set) :Int;";
  }
}