package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;

import java.util.List;

public class ConvertVariableToPropertyDefaultIntention extends ConvertVariableToPropertyIntentionBase {

  @Override
  public String getFamilyName() {
    return HaxeBundle.message("haxe.quickfix.var.to.property");
  }

  @Override
  public String getText() {
    return HaxeBundle.message("haxe.quickfix.var.to.property.default");
  }


  protected String getPropertyElementString() {
    return "var tmp (default, default) :Int;";
  }
}