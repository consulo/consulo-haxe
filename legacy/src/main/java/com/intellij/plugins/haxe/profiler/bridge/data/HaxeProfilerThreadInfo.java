package com.intellij.plugins.haxe.profiler.bridge.data;

import consulo.execution.profiler.model.ThreadInfo;

/** A captured thread as the IU profiler views list it. */
record HaxeProfilerThreadInfo(String name, String nativeId) implements ThreadInfo {

  @Override
  public String getName() {
    return name;
  }

  @Override
  public String getNativeId() {
    return nativeId;
  }
}
