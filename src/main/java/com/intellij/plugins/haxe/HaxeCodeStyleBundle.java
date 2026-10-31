package com.intellij.plugins.haxe;

import consulo.component.util.localize.AbstractBundle;
import com.intellij.DynamicBundle;

import java.lang.ref.Reference;
import java.lang.ref.SoftReference;
import java.util.ResourceBundle;

/** Code style and formatting settings UI: tab titles, option labels, hxformat.json integration. */
public class HaxeCodeStyleBundle extends DynamicBundle {
  private static Reference<ResourceBundle> ourBundle;

  private static final String BUNDLE = "messages.HaxeCodeStyleBundle";

  public HaxeCodeStyleBundle() {
    super(BUNDLE);
  }

  public static String message(String key, Object... params) {
    return AbstractBundle.message(getBundle(), key, params);
  }

  private static ResourceBundle getBundle() {
    ResourceBundle bundle = null;

    if (ourBundle != null) bundle = ourBundle.get();

    if (bundle == null) {
      bundle = ResourceBundle.getBundle(BUNDLE);
      ourBundle = new SoftReference<>(bundle);
    }
    return bundle;
  }
}
