package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.project.Project;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ComponentScope;

/**
 * Project-level Haxe build tool configuration (v2), shown under Settings | Build Tools | Haxe:
 * the Haxe SDK plus paths to the commonly used companion tools. Empty paths mean
 * "auto-detect" (from the SDK or the system PATH).
 */
@ServiceAPI(ComponentScope.PROJECT)
public interface HaxeBuildToolSettings {

  static HaxeBuildToolSettings getInstance(Project project) {
    return project.getService(HaxeBuildToolSettings.class);
  }

  /** Name of the Haxe SDK in the SDK table, or {@code null} when none is selected. */
  @Nullable
  String getSdkName();

  void setSdkName(@Nullable String sdkName);

  String getNekoPath();

  void setNekoPath(String path);

  String getHashlinkPath();

  void setHashlinkPath(String path);

  String getHaxelibPath();

  void setHaxelibPath(String path);

  String getNodePath();

  void setNodePath(String path);

  /** Standalone Flash player (projector) overriding the Haxe SDK's runtimes entry; empty = no override. */
  String getFlashPlayerPath();

  void setFlashPlayerPath(String path);

  /** Name of a Flex/AIR SDK entry in the SDK table overriding the Haxe SDK's runtimes entry; empty = no override. */
  String getFlexSdkName();

  void setFlexSdkName(String name);

  /**
   * Whether the project keeps a haxe compilation server ({@code --server-listen},
   * {@code --wait} on Haxe 3) for faster compiles.
   */
  boolean isCompilationServerEnabled();

  void setCompilationServerEnabled(boolean enabled);

  /** Fixed server port, or 0 to pick a free port automatically. */
  int getCompilationServerPort();

  void setCompilationServerPort(int port);

  /** Extra arguments passed to the server process (e.g. "-v"). */
  String getCompilationServerArguments();

  void setCompilationServerArguments(String arguments);

  /**
   * Whether test compiles inject the live utest reporter (a {@code --macro}
   * patching utest's Runner), streaming per-test events instead of waiting for
   * the end-of-run batch. Injection degrades to the batch reporter on any
   * incompatibility; this switch turns it off entirely.
   */
  boolean isLiveTestReporting();

  void setLiveTestReporting(boolean enabled);
}
