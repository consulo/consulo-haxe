package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.localize.LocalizeValue;

public class ConvertVariableToPropertyReadOnlyIntention extends ConvertVariableToPropertyIntentionBase {


  public String getFamilyName() {
    return HaxeBundle.message("haxe.quickfix.var.to.property");
  }

  @Override
  public LocalizeValue getText() {
    return HaxeBundle.messageValue("haxe.quickfix.var.to.property.read.only");
  }


  protected String getPropertyElementString() {
    return "var tmp (get, never) :Int;";
  }
}