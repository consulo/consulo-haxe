package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;

public class ConvertVariableToPropertyReadOnlyIntention extends ConvertVariableToPropertyIntentionBase {

  @Override
  public String getFamilyName() {
    return HaxeBundle.message("haxe.quickfix.var.to.property");
  }

  @Override
  public String getText() {
    return HaxeBundle.message("haxe.quickfix.var.to.property.read.only");
  }


  protected String getPropertyElementString() {
    return "var tmp (get, never) :Int;";
  }
}