package com.intellij.plugins.haxe.v2.buildtools;

import consulo.process.PathEnvironmentVariableUtil;
import consulo.project.Project;
import consulo.content.bundle.Sdk;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkType;
import com.intellij.plugins.haxe.util.HaxeSdkUtilBase;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildToolSettings;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeEnvironmentStore;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import consulo.content.bundle.SdkTable;

/**
 * Resolves tool executables for a project from the v2 build tool settings,
 * falling back to any registered Haxe SDK and finally the system PATH.
 */
public final class HaxeToolPathResolver {

  private HaxeToolPathResolver() {
  }

  /**
   * Absolute path to the haxe compiler of the named SDK (a container's
   * environment SDK; null names the project default), otherwise the bare
   * executable name for a PATH lookup.
   */
  public static String resolveHaxeExecutable(Project project, @Nullable String preferredSdkName) {
    Sdk sdk = findSdk(project, preferredSdkName);
    if (sdk != null && sdk.getHomePath() != null) {
      String compilerPath = HaxeSdkUtilBase.getCompilerPathByFolderPath(sdk.getHomePath());
      if (compilerPath != null) {
        return compilerPath;
      }
    }
    return HaxeSdkUtilBase.getExecutableName("haxe");
  }

  /**
   * Absolute path to haxelib of the named SDK (a container's environment
   * SDK; null names the project default), through {@link HaxeRuntimeTool#HAXELIB}; the bare name
   * when nothing resolves, for a PATH lookup at launch. Every v2 haxelib call
   * resolves through here, so installs, the installed-library list and
   * {@code haxelib path} agree on the haxelib.
   */
  public static String resolveHaxelibExecutable(Project project, @Nullable String preferredSdkName) {
    return resolveRuntimeOrBareName(HaxeRuntimeTool.HAXELIB, project, preferredSdkName);
  }

  /**
   * Absolute path to the neko runtime through {@link HaxeRuntimeTool#NEKO};
   * the bare name only as the last resort (run configurations validate the
   * file exists, so a bare name must have been genuinely unresolvable).
   */
  public static String resolveNekoExecutable(Project project, @Nullable String preferredSdkName) {
    return resolveRuntimeOrBareName(HaxeRuntimeTool.NEKO, project, preferredSdkName);
  }

  /**
   * Path to the node runtime for js-target runs through
   * {@link HaxeRuntimeTool#NODE}; null when nothing resolves (a js run then
   * reports the missing runtime instead of failing on a bare name).
   */
  @Nullable
  public static String resolveNodeExecutable(Project project, @Nullable String preferredSdkName) {
    return resolveRuntime(HaxeRuntimeTool.NODE, project, preferredSdkName);
  }

  private static String resolveRuntimeOrBareName(HaxeRuntimeTool tool, Project project, @Nullable String preferredSdkName) {
    String resolved = resolveRuntime(tool, project, preferredSdkName);
    return resolved != null ? resolved : tool.executableName();
  }

  /**
   * The tool's {@link HaxeRuntimeTool} lookup for the project and the named
   * SDK, except that an unresolvable Build Tools override comes back
   * verbatim: validation then fails on the configured value instead of a
   * typo silently running a different copy from the SDK or PATH.
   */
  @Nullable
  private static String resolveRuntime(HaxeRuntimeTool tool, Project project, @Nullable String preferredSdkName) {
    String configured = tool.override(project);
    if (!configured.isBlank()) {
      String resolved = tool.executableOrInDirectory(configured);
      return resolved != null ? resolved : configured;
    }
    return tool.inheritedDefault(findSdk(project, preferredSdkName), HaxeRuntimeTool.PROCESS_ENVIRONMENT);
  }

  /** What empty Build Tools overrides inherit, for display as grayed defaults. Null members mean nothing resolves. */
  public record InheritedRuntimeDefaults(@Nullable String haxelib,
                                         @Nullable String neko,
                                         @Nullable String hashlink,
                                         @Nullable String node) {
  }

  /**
   * The values empty Build Tools overrides would inherit from the named SDK
   * (or, with no name, the first registered Haxe SDK - the same fallback the
   * resolve methods use), each runtime through its {@link HaxeRuntimeTool}
   * row. Display-only: computed against the panel's CURRENT selection, which
   * may not be applied yet.
   */
  public static InheritedRuntimeDefaults inheritedRuntimeDefaults(@Nullable String sdkName) {
    Sdk sdk = sdkName != null ? SdkTable.getInstance().findSdk(sdkName) : null;
    if (sdk == null) {
      List<Sdk> haxeSdks = SdkTable.getInstance().getSdksOfType(HaxeSdkType.getInstance());
      sdk = haxeSdks.isEmpty() ? null : haxeSdks.getFirst();
    }

    return new InheritedRuntimeDefaults(
      HaxeRuntimeTool.HAXELIB.inheritedDefault(sdk, HaxeRuntimeTool.PROCESS_ENVIRONMENT),
      HaxeRuntimeTool.NEKO.inheritedDefault(sdk, HaxeRuntimeTool.PROCESS_ENVIRONMENT),
      HaxeRuntimeTool.HASHLINK.inheritedDefault(sdk, HaxeRuntimeTool.PROCESS_ENVIRONMENT),
      HaxeRuntimeTool.NODE.inheritedDefault(sdk, HaxeRuntimeTool.PROCESS_ENVIRONMENT));
  }

  /** The executable a PATH lookup picks (absolute), or null. */
  @Nullable
  public static String pathDetectedExecutable(String executableName) {
    File onPath = PathEnvironmentVariableUtil.findInPath(HaxeSdkUtilBase.getExecutableName(executableName));
    return onPath != null ? onPath.getAbsolutePath() : null;
  }

  /** The named SDK when registered, else {@link #findConfiguredSdk}. */
  @Nullable
  public static Sdk findSdk(Project project, @Nullable String preferredSdkName) {
    if (preferredSdkName != null) {
      Sdk preferred = SdkTable.getInstance().findSdk(preferredSdkName);
      if (preferred != null) {
        return preferred;
      }
    }
    return findConfiguredSdk(project);
  }

  /**
   * The SDK the container's tool invocations run with: its Environment SDK when
   * registered, else the Build Tools SDK, else any registered Haxe SDK — the
   * same fallback chain the resolve*Executable methods use. Contrast
   * {@link #effectiveSdkName}, which reports what is CONFIGURED; this reports
   * what will actually be USED.
   */
  @Nullable
  public static Sdk resolveSdk(Project project, String containerId) {
    return findSdk(project, HaxeEnvironmentStore.getInstance(project).getSdkName(containerId));
  }

  /**
   * The SDK a module compiles and resolves against: its Environment SDK when
   * set, else the project-wide one from Build Tools | Haxe. Null when neither
   * is configured — the editor then asks the user to pick one. This is the
   * single authority; nothing consults the Project SDK. For the SDK a tool
   * process should actually run with (permissive fallbacks), use
   * {@link #resolveSdk}.
   */
  @Nullable
  public static String effectiveSdkName(Project project, String containerId) {
    String environmentSdk = HaxeEnvironmentStore.getInstance(project).getSdkName(containerId);
    if (environmentSdk != null && SdkTable.getInstance().findSdk(environmentSdk) != null) {
      return environmentSdk;
    }
    String settingsSdk = HaxeBuildToolSettings.getInstance(project).getSdkName();
    return settingsSdk != null && SdkTable.getInstance().findSdk(settingsSdk) != null ? settingsSdk : null;
  }

  /** The SDK selected in Build Tools | Haxe, or the first registered Haxe SDK, or null. */
  @Nullable
  public static Sdk findConfiguredSdk(Project project) {
    String sdkName = HaxeBuildToolSettings.getInstance(project).getSdkName();
    if (sdkName != null) {
      Sdk sdk = SdkTable.getInstance().findSdk(sdkName);
      if (sdk != null) {
        return sdk;
      }
    }
    List<Sdk> haxeSdks = SdkTable.getInstance().getSdksOfType(HaxeSdkType.getInstance());
    return haxeSdks.isEmpty() ? null : haxeSdks.getFirst();
  }
}
