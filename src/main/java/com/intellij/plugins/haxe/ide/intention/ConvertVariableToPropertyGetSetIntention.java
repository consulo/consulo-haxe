package com.intellij.plugins.haxe.ide.intention;

import com.intellij.plugins.haxe.HaxeBundle;

import java.util.List;
import consulo.localize.LocalizeValue;

public class ConvertVariableToPropertyGetSetIntention extends ConvertVariableToPropertyIntentionBase {


  public String getFamilyName() {
    return HaxeBundle.message("haxe.quickfix.var.to.property");
  }

  @Override
  public LocalizeValue getText() {
    return HaxeBundle.messageValue("haxe.quickfix.var.to.property.getset");
  }


  protected String getPropertyElementString() {
    return "var tmp (get, set) :Int;";
  }
}