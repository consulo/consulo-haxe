package com.intellij.plugins.haxe;

import consulo.localize.LocalizeKey;
import consulo.localize.LocalizeValue;

/**
 * Consulo: messages live in LOCALIZE-LIB ({@code consulo.haxe.HaxeCompilerBundleLocalize.yaml}, converted from
 * upstream's {@code messages/HaxeCompilerBundle.properties}); keys are looked up dynamically so upstream call sites stay as they are.
 */
public final class HaxeCompilerBundle {
  public static final String ID = "consulo.haxe.HaxeCompilerBundleLocalize";

  private HaxeCompilerBundle() {
  }

  public static String message(String key, Object... params) {
    return messageValue(key, params).get();
  }

  public static LocalizeValue messageValue(String key, Object... params) {
    // Consulo: localize keys must be valid identifiers - "-" is stored as "_"
    return LocalizeKey.of(ID, key.replace('-', '_')).getValue(params);
  }
}
