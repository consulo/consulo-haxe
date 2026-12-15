package com.intellij.plugins.haxe.profiler.bridge.data;

import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.bridge.HaxeProfilerFormats;
import consulo.execution.profiler.ProfilerValueMetric;

import java.util.Locale;

/**
 * The metrics the Haxe call trees carry. Time stays in MICROSECONDS with
 * adaptive formatting, so exact sub-millisecond zone times do not floor to 0.
 * <p>
 * Consulo: the platform's {@link ProfilerValueMetric} in place of IntelliJ's
 * ValueMetric; the name is the one of upstream's call tree (the views' metric
 * selector), the formatter writes the Total / Self values.
 */
final class HaxeValueMetrics {

  private HaxeValueMetrics() {
  }

  static final ProfilerValueMetric TIME_MICROSECONDS =
    new ProfilerValueMetric("haxe.time.us", HaxeProfilerBundle.messageValue("haxe.profiler.tree.name"), HaxeProfilerFormats::formatUs);

  static final ProfilerValueMetric INVOCATIONS =
    new ProfilerValueMetric("haxe.invocations", HaxeProfilerBundle.messageValue("haxe.profiler.tree.invocations"), HaxeValueMetrics::formatCount);

  static final ProfilerValueMetric SAMPLES =
    new ProfilerValueMetric("haxe.samples", HaxeProfilerBundle.messageValue("haxe.profiler.tree.samples"), HaxeValueMetrics::formatCount);

  private static String formatCount(long count) {
    return String.format(Locale.ROOT, "%,d", count);
  }
}
