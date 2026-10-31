package com.intellij.plugins.haxe;

import consulo.component.util.localize.AbstractBundle;
import com.intellij.DynamicBundle;
import java.lang.ref.Reference;
import java.lang.ref.SoftReference;
import java.util.ResourceBundle;

/** Messages of the profiler integration: snapshot parsers, capture UI and the IU bridge. */
public class HaxeProfilerBundle extends DynamicBundle {
  private static Reference<ResourceBundle> ourBundle;

  private static final String BUNDLE = "messages.HaxeProfilerBundle";

  public HaxeProfilerBundle() {
    super(BUNDLE);
  }

  public static String message(String key, Object... params) {
    return AbstractBundle.message(getBundle(), key, params);
  }

  private static ResourceBundle getBundle() {
    ResourceBundle bundle = null;
    if (ourBundle != null) {
      bundle = ourBundle.get();
    }
    if (bundle == null) {
      bundle = ResourceBundle.getBundle(BUNDLE);
      ourBundle = new SoftReference<>(bundle);
    }
    return bundle;
  }
}
