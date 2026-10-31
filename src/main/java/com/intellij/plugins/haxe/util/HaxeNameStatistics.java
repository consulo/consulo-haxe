package com.intellij.plugins.haxe.util;

import consulo.ide.impl.psi.statistics.StatisticsInfo;
import consulo.ide.impl.psi.statistics.StatisticsManager;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import consulo.language.statistician.StatisticsInfo;
import consulo.language.statistician.StatisticsManager;

/**
 * Remembers which names the user picked, in the platform's statistics store.
 * A value is described by three things: the kind of declaration, the
 * property its initializer is about, and its type. A pick counts under the
 * full description and also under the property alone and the type alone,
 * so a name chosen for one {@code Sprite} field is suggested for the next
 * {@code Sprite} field whatever its initializer. In the store, a
 * description is the statistics context and the name its value.
 */
public final class HaxeNameStatistics {
  private static final String CONTEXT_PREFIX = "haxeName#";
  /**
   * A name nothing else suggests is still offered once it was picked at
   * least this often, and at least half as often as the most picked name.
   */
  private static final int FREQUENT_USE_FLOOR = 3;

  private HaxeNameStatistics() {
  }

  /** Counts the pick under the full description and under each of its parts. */
  public static void recordChosen(HaxeNameKind kind, @Nullable String propertyName, @Nullable String typeText, String name) {
    if (propertyName == null && typeText == null) return;
    StatisticsManager statistics = StatisticsManager.getInstance();
    statistics.incUseCount(info(kind, propertyName, typeText, name));
    if (propertyName != null && typeText != null) {
      statistics.incUseCount(info(kind, propertyName, null, name));
      statistics.incUseCount(info(kind, null, typeText, name));
    }
  }

  /** Names picked often enough for this description that are not among {@code names} yet. */
  public static List<String> frequentlyChosen(HaxeNameKind kind,
                                              @Nullable String propertyName,
                                              @Nullable String typeText,
                                              List<String> names) {
    List<String> frequent = new ArrayList<>();
    for (String context : contexts(kind, propertyName, typeText)) {
      StatisticsInfo[] chosen = StatisticsManager.getInstance().getAllValues(context);
      int mostChosen = 0;
      for (StatisticsInfo info : chosen) mostChosen = Math.max(mostChosen, useCount(info));
      int floor = Math.max(FREQUENT_USE_FLOOR, mostChosen / 2);
      for (StatisticsInfo info : chosen) {
        String name = info.getValue();
        if (useCount(info) >= floor && !names.contains(name) && !frequent.contains(name)) frequent.add(name);
      }
    }
    return frequent;
  }

  /** The names sorted by how often they were picked for this description; names never picked keep their order. */
  public static List<String> mostChosenFirst(HaxeNameKind kind,
                                             @Nullable String propertyName,
                                             @Nullable String typeText,
                                             List<String> names) {
    List<String> sorted = new ArrayList<>(names);
    Comparator<String> byUse = Comparator.comparingInt(name -> useCount(kind, propertyName, typeText, name));
    sorted.sort(byUse.reversed());
    return sorted;
  }

  private static int useCount(HaxeNameKind kind, @Nullable String propertyName, @Nullable String typeText, String name) {
    int count = 0;
    for (String context : contexts(kind, propertyName, typeText)) {
      count += useCount(new StatisticsInfo(context, name));
    }
    return count;
  }

  private static int useCount(StatisticsInfo info) {
    return StatisticsManager.getInstance().getUseCount(info);
  }

  /** The full description first, then the property alone and the type alone. */
  private static List<String> contexts(HaxeNameKind kind, @Nullable String propertyName, @Nullable String typeText) {
    List<String> contexts = new ArrayList<>();
    if (propertyName != null || typeText != null) contexts.add(context(kind, propertyName, typeText));
    if (propertyName != null && typeText != null) {
      contexts.add(context(kind, propertyName, null));
      contexts.add(context(kind, null, typeText));
    }
    return contexts;
  }

  private static StatisticsInfo info(HaxeNameKind kind, @Nullable String propertyName, @Nullable String typeText, String name) {
    return new StatisticsInfo(context(kind, propertyName, typeText), name);
  }

  private static String context(HaxeNameKind kind, @Nullable String propertyName, @Nullable String typeText) {
    return CONTEXT_PREFIX + kind + "#" + (propertyName == null ? "" : propertyName) + "#" + (typeText == null ? "" : typeText);
  }
}
