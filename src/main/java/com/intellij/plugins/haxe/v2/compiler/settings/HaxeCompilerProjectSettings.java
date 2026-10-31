package com.intellij.plugins.haxe.v2.compiler.settings;

import jakarta.inject.Inject;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.compiler.HaxeLanguageLevel;
import com.intellij.plugins.haxe.v2.compiler.HaxeLanguageLevelUtil;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import jakarta.inject.Singleton;
import consulo.annotation.component.ServiceImpl;

/**
 * Persistent implementation of {@link HaxeCompilerSettings}, stored in {@code .idea/haxeCompiler.xml}.
 */
@State(name = "HaxeCompilerConfiguration", storages = @Storage("haxeCompiler.xml"))
@Singleton
@ServiceImpl
public final class HaxeCompilerProjectSettings implements HaxeCompilerSettings, PersistentStateComponent<HaxeCompilerProjectSettings.State> {

  /** Stored in place of a version to select "use compiler level" mode. */
  static final String USE_COMPILER_LEVEL = "auto";

  public static final class State {
    public String defaultLanguageLevel = USE_COMPILER_LEVEL;
    // keys are CONTAINER ids (module name, or /project-root); the field
    // name is the option name stored in haxeCompiler.xml
    public Map<String, String> moduleLanguageLevels = new TreeMap<>();
    public boolean compilerDiagnostics = false;
    public boolean compilerDiagnosticsErrors = true;
    public boolean compilerDiagnosticsUnusedImports = false;
    public boolean compilerDiagnosticsRemovableCode = false;
    public boolean compilerDiagnosticsOnly = false;
    public boolean useLanguageLevelForConditionals = true;
    public String completionMode = HaxeCompletionMode.IDE_AND_COMPILER.getId();
    public boolean compilerIdeFeatures = false;
    public boolean compilerFeatureInlays = true;
    public boolean compilerFeatureFindUsages = true;
    public boolean compilerFeatureNavigation = true;
    public boolean compilerFeatureGeneratedMemberPreview = true;
    public boolean compilerFeatureCompletion = true;
    // a connection mode per server generation: displayConnectionMode is haxe 4 and later's
    public String displayConnectionMode = HaxeDisplayConnectionMode.DEFAULT.getId();
    public String haxe3DisplayConnectionMode = HaxeDisplayConnectionMode.DEFAULT.getId();
  }

  private final @Nullable Project project;
  private State state = new State();

  /** Null project (tests): "use compiler level" cannot resolve an SDK and falls back to the latest level. */
  @Inject
  public HaxeCompilerProjectSettings(@Nullable Project project) {
    this.project = project;
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.moduleLanguageLevels == null) {
      state.moduleLanguageLevels = new TreeMap<>();
    }
    this.state = state;
  }

  @Override
  public HaxeLanguageLevel getDefaultLanguageLevel() {
    return defaultLevelFor(null);
  }

  @Override
  public @Nullable HaxeLanguageLevel getExplicitDefaultLanguageLevel() {
    return HaxeLanguageLevel.fromVersionString(state.defaultLanguageLevel);
  }

  @Override
  public void setDefaultLanguageLevel(@Nullable HaxeLanguageLevel level) {
    state.defaultLanguageLevel = level == null ? USE_COMPILER_LEVEL : level.getVersionString();
  }

  // In "use compiler level" mode (also the fallback for unparsable stored
  // values) the container's SDK decides; latest() when no SDK is registered.
  private HaxeLanguageLevel defaultLevelFor(@Nullable String containerId) {
    HaxeLanguageLevel explicit = getExplicitDefaultLanguageLevel();
    if (explicit != null) return explicit;
    HaxeLanguageLevel fromCompiler = project == null ? null : HaxeLanguageLevelUtil.fromCompiler(project, containerId);
    return fromCompiler != null ? fromCompiler : HaxeLanguageLevel.latest();
  }

  @Override
  public Map<String, HaxeLanguageLevel> getContainerLanguageLevelOverrides() {
    Map<String, HaxeLanguageLevel> result = new LinkedHashMap<>();
    state.moduleLanguageLevels.forEach((containerId, version) -> {
      HaxeLanguageLevel level = HaxeLanguageLevel.fromVersionString(version);
      if (level != null) {
        result.put(containerId, level);
      }
    });
    return result;
  }

  @Override
  public void setContainerLanguageLevelOverrides(Map<String, HaxeLanguageLevel> overrides) {
    Map<String, String> serialized = new TreeMap<>();
    overrides.forEach((containerId, level) -> serialized.put(containerId, level.getVersionString()));
    state.moduleLanguageLevels = serialized;
  }

  @Override
  public @Nullable HaxeLanguageLevel getContainerLanguageLevelOverride(String containerId) {
    return HaxeLanguageLevel.fromVersionString(state.moduleLanguageLevels.get(containerId));
  }

  @Override
  public void setContainerLanguageLevelOverride(String containerId, @Nullable HaxeLanguageLevel level) {
    if (level == null) {
      state.moduleLanguageLevels.remove(containerId);
    }
    else {
      state.moduleLanguageLevels.put(containerId, level.getVersionString());
    }
  }

  @Override
  public HaxeLanguageLevel getEffectiveLanguageLevel(String containerId) {
    HaxeLanguageLevel override = getContainerLanguageLevelOverride(containerId);
    return override != null ? override : defaultLevelFor(containerId);
  }

  @Override
  public boolean isCompilerDiagnosticsEnabled() {
    return state.compilerDiagnostics;
  }

  @Override
  public void setCompilerDiagnosticsEnabled(boolean enabled) {
    state.compilerDiagnostics = enabled;
  }

  @Override
  public boolean isDiagnosticsErrorsEnabled() {
    return state.compilerDiagnosticsErrors;
  }

  @Override
  public void setDiagnosticsErrorsEnabled(boolean enabled) {
    state.compilerDiagnosticsErrors = enabled;
  }

  @Override
  public boolean isDiagnosticsUnusedImportsEnabled() {
    return state.compilerDiagnosticsUnusedImports;
  }

  @Override
  public void setDiagnosticsUnusedImportsEnabled(boolean enabled) {
    state.compilerDiagnosticsUnusedImports = enabled;
  }

  @Override
  public boolean isDiagnosticsRemovableCodeEnabled() {
    return state.compilerDiagnosticsRemovableCode;
  }

  @Override
  public void setDiagnosticsRemovableCodeEnabled(boolean enabled) {
    state.compilerDiagnosticsRemovableCode = enabled;
  }

  @Override
  public boolean isCompilerDiagnosticsOnly() {
    return state.compilerDiagnosticsOnly;
  }

  @Override
  public void setCompilerDiagnosticsOnly(boolean enabled) {
    state.compilerDiagnosticsOnly = enabled;
  }

  @Override
  public boolean isUseLanguageLevelForConditionals() {
    return state.useLanguageLevelForConditionals;
  }

  @Override
  public void setUseLanguageLevelForConditionals(boolean enabled) {
    state.useLanguageLevelForConditionals = enabled;
  }

  @Override
  public HaxeCompletionMode getCompletionMode() {
    return HaxeCompletionMode.fromId(state.completionMode);
  }

  @Override
  public void setCompletionMode(HaxeCompletionMode mode) {
    state.completionMode = mode.getId();
  }

  @Override
  public boolean isCompilerIdeFeaturesEnabled() {
    return state.compilerIdeFeatures;
  }

  @Override
  public void setCompilerIdeFeaturesEnabled(boolean enabled) {
    state.compilerIdeFeatures = enabled;
  }

  @Override
  public boolean isCompilerInlaysEnabled() {
    return state.compilerFeatureInlays;
  }

  @Override
  public void setCompilerInlaysEnabled(boolean enabled) {
    state.compilerFeatureInlays = enabled;
  }

  @Override
  public boolean isCompilerFindUsagesEnabled() {
    return state.compilerFeatureFindUsages;
  }

  @Override
  public void setCompilerFindUsagesEnabled(boolean enabled) {
    state.compilerFeatureFindUsages = enabled;
  }

  @Override
  public boolean isCompilerNavigationEnabled() {
    return state.compilerFeatureNavigation;
  }

  @Override
  public void setCompilerNavigationEnabled(boolean enabled) {
    state.compilerFeatureNavigation = enabled;
  }

  @Override
  public boolean isGeneratedMemberPreviewEnabled() {
    return state.compilerFeatureGeneratedMemberPreview;
  }

  @Override
  public void setGeneratedMemberPreviewEnabled(boolean enabled) {
    state.compilerFeatureGeneratedMemberPreview = enabled;
  }

  @Override
  public boolean isCompilerCompletionEnabled() {
    return state.compilerFeatureCompletion;
  }

  @Override
  public void setCompilerCompletionEnabled(boolean enabled) {
    state.compilerFeatureCompletion = enabled;
  }

  @Override
  public HaxeDisplayConnectionMode getDisplayConnectionMode(HaxeServerGeneration generation) {
    String id = generation == HaxeServerGeneration.HAXE_3 ? state.haxe3DisplayConnectionMode : state.displayConnectionMode;
    return HaxeDisplayConnectionMode.fromId(id);
  }

  @Override
  public void setDisplayConnectionMode(HaxeServerGeneration generation, HaxeDisplayConnectionMode mode) {
    if (generation == HaxeServerGeneration.HAXE_3) {
      state.haxe3DisplayConnectionMode = mode.getId();
    }
    else {
      state.displayConnectionMode = mode.getId();
    }
  }
}
