package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;

import java.util.List;

public class ConvertVariableToPropertyGetSetIntention extends ConvertVariableToPropertyIntentionBase {

  @Override
  public String getFamilyName() {
    return HaxeBundle.message("haxe.quickfix.var.to.property");
  }

  @Override
  public String getText() {
    return HaxeBundle.message("haxe.quickfix.var.to.property.getset");
  }


  protected String getPropertyElementString() {
    return "var tmp (get, set) :Int;";
  }
}