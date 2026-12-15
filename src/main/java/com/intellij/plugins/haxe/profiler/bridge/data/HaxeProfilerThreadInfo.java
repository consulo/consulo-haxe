package com.intellij.plugins.haxe.profiler.bridge.data;

import consulo.execution.profiler.model.ThreadInfo;

/** A captured thread as the profiler views list it. */
// Consulo: the platform's ThreadInfo has no native id; it is kept for equality only
record HaxeProfilerThreadInfo(String name, String nativeId) implements ThreadInfo {

  @Override
  public String getName() {
    return name;
  }
}
