package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.language.codeStyle.CodeStyle;
import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.logging.Logger;
import consulo.application.dumb.IndexNotReadyException;
import consulo.project.Project;
import consulo.project.util.ProjectUtil;
import consulo.util.lang.StringUtil;
import consulo.component.util.ModificationTracker;
import consulo.component.util.SimpleModificationTracker;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.VirtualFileManager;
import consulo.virtualFileSystem.event.BulkFileListener;
import consulo.virtualFileSystem.event.VFileEvent;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyleSettings;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;
import consulo.language.codeStyle.CodeStyleSettingsManager;
import consulo.language.psi.search.FilenameIndex;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.util.io.PathUtil;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;
import java.io.InputStream;

/**
 * Manages the project's hxformat.json configs for
 * {@link HxformatSettingsModifier}. It finds the config that governs a file,
 * parses it (cached per path), persists the fallback config the user chose
 * with "Use as Haxe Formatting Rules", and switches the integration on or
 * off.
 * <p>
 * Any VFS change to a file named hxformat.json, and any change of the
 * fallback, clears the parse cache, increments the modification tracker and
 * asks the platform to recompute code style. The tracker invalidates the
 * per-file transient settings built from a config.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeHxformatConfig", storages = @Storage("haxeFormatter.xml"))
public final class HxformatConfigs implements PersistentStateComponent<HxformatConfigs.State> {

  public static final class State {
    public String overrideConfigUrl;
  }

  private static final Logger LOG = Logger.getInstance(HxformatConfigs.class);
  // a configured ObjectMapper is thread-safe, so one instance serves every parse
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final Map<String, CachedConfig> parsedByPath = new ConcurrentHashMap<>();
  private final SimpleModificationTracker tracker = new SimpleModificationTracker();
  private final Project project;
  private State state = new State();

  public static HxformatConfigs getInstance(Project project) {
    return project.getService(HxformatConfigs.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state;
  }

  @Inject
  public HxformatConfigs(Project project) {
    this.project = project;
    project.getMessageBus().connect().subscribe(BulkFileListener.class, new BulkFileListener() {
      @Override
      public void after(List<? extends VFileEvent> events) {
        for (VFileEvent event : events) {
          // match the file NAME - a path ending in "myhxformat.json" is unrelated
          if (!HaxeToolConfigs.FORMATTER_CONFIG_NAME.equals(PathUtil.getFileName(event.getPath()))) continue;
          parsedByPath.clear();
          tracker.incModificationCount();
          CodeStyleSettingsManager.getInstance(project).notifyCodeStyleSettingsChanged();
          return;
        }
      }
    });
  }

  /**
   * The nearest hxformat.json in the file's directory or above it; else the
   * chosen fallback config; else null. The upward search is the CLI's: for a
   * file inside the project it stops at the project base directory, for one
   * outside it (a library or SDK source) it reaches the file-system root.
   * Content roots are no boundary, so a config at the project root also
   * governs nested modules.
   */
  @Nullable
  public static VirtualFile findConfig(Project project, VirtualFile file) {
    VirtualFile projectDir = project.getBaseDir();
    for (VirtualFile dir = file.getParent(); dir != null; dir = dir.getParent()) {
      VirtualFile config = dir.findChild(HaxeToolConfigs.FORMATTER_CONFIG_NAME);
      if (config != null && !config.isDirectory()) {
        return config;
      }
      if (dir.equals(projectDir)) {
        break;
      }
    }
    return getInstance(project).overrideConfig();
  }

  /** The chosen fallback config, or null when unset or gone from disk. */
  @Nullable
  public VirtualFile overrideConfig() {
    String url = state.overrideConfigUrl;
    if (StringUtil.isEmpty(url)) return null;
    // a VFS URL, so the config resolves in whatever filesystem holds it
    VirtualFile file = VirtualFileManager.getInstance().findFileByUrl(url);
    return file != null && file.isValid() && !file.isDirectory() ? file : null;
  }

  @Nullable
  public String overrideConfigUrl() {
    return state.overrideConfigUrl;
  }

  /**
   * Whether any config can govern a file of the project: the fallback is
   * set, or an hxformat.json lies in the project scope. Runs on any thread.
   */
  public boolean anyConfigAvailable() {
    return overrideConfig() != null || HaxeReadActions.compute(this::projectHasConfigFile);
  }

  private boolean projectHasConfigFile() {
    GlobalSearchScope scope = GlobalSearchScope.projectScope(project);
    try {
      return !FilenameIndex.getVirtualFilesByName(project, HaxeToolConfigs.FORMATTER_CONFIG_NAME, scope).isEmpty();
    }
    catch (IndexNotReadyException e) {
      // dumb mode: a config may exist, so the note stays rather than flickers
      return true;
    }
  }

  /** Sets (or clears, with null) the fallback config and re-triggers code style recalculation. */
  public void setOverrideConfigUrl(@Nullable String url) {
    state.overrideConfigUrl = url;
    parsedByPath.clear();
    tracker.incModificationCount();
    CodeStyleSettingsManager.getInstance(project).notifyCodeStyleSettingsChanged();
  }

  /** Switches the scheme's hxformat integration ({@link HaxeCodeStyleSettings#USE_PROJECT_HXFORMAT}) and re-triggers code style recalculation. */
  public void setIntegrationEnabled(boolean enabled) {
    CodeStyle.getSettings(project).getCustomSettings(HaxeCodeStyleSettings.class).USE_PROJECT_HXFORMAT = enabled;
    CodeStyleSettingsManager.getInstance(project).notifyCodeStyleSettingsChanged();
  }

  /** Incremented whenever an hxformat.json or the fallback choice changes; the transient settings depend on it. */
  public ModificationTracker tracker() {
    return tracker;
  }

  /** The parsed config, or null when the file cannot be read or parsed. */
  @Nullable
  public JsonNode parsed(VirtualFile configFile) {
    CachedConfig cached = parsedByPath.get(configFile.getPath());
    if (cached != null && cached.stamp == configFile.getModificationStamp()) {
      return cached.root;
    }
    JsonNode root = null;
    try {
      root = readJsonTree(configFile);
    }
    catch (Exception e) {
      LOG.warn("cannot parse " + configFile.getPath() + ": " + e.getMessage());
    }
    parsedByPath.put(configFile.getPath(), new CachedConfig(configFile.getModificationStamp(), root));
    return root;
  }

  /**
   * The file's JSON tree; loadText honors the file's detected charset/BOM.
   * An unreadable file throws IOException, malformed JSON a JacksonException.
   */
  static JsonNode readJsonTree(VirtualFile file) throws IOException {
    return MAPPER.readTree(VirtualFileUtil.loadText(file));
  }

  // Consulo: the scheme importer receives a stream
  static JsonNode readJsonTree(InputStream inputStream) throws IOException {
    return MAPPER.readTree(inputStream);
  }

  private record CachedConfig(long stamp, @Nullable JsonNode root) {
  }
}
