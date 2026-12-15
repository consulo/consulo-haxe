package com.intellij.plugins.haxe.profiler.hxt;

import com.intellij.plugins.haxe.profiler.model.ProfilerSnapshot;

/**
 * What an HXTS session file holds, by container version: v1 files carry a
 * sampled capture (the telemetry lane), the zone-capture version
 * ({@code HxtZoneWriter.VERSION}) an exact zone capture (the tracy lane)
 * served from disk through its store. One extension, one container, two data
 * shapes.
 */
public sealed interface HxtCapture {

  record Samples(ProfilerSnapshot snapshot) implements HxtCapture {
  }

  record Zones(HxtZoneStore store) implements HxtCapture {
  }
}
