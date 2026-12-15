package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.util.lang.StringUtil;
import org.jspecify.annotations.Nullable;
import jakarta.inject.Singleton;
import consulo.annotation.component.ServiceImpl;

/**
 * Persistent implementation of {@link HaxeBuildToolSettings}, stored in {@code .idea/haxeBuildTools.xml}.
 */
@State(name = "HaxeBuildToolSettings", storages = @Storage("haxeBuildTools.xml"))
@Singleton
@ServiceImpl
public final class HaxeBuildToolProjectSettings implements HaxeBuildToolSettings, PersistentStateComponent<HaxeBuildToolProjectSettings.State> {

  public static final class State {
    public String sdkName;
    public String nekoPath = "";
    public String hashlinkPath = "";
    public String haxelibPath = "";
    public String nodePath = "";
    public String flashPlayerPath = "";
    public String flexSdkName = "";
    // on by default: compiler-backed features (diagnostics, generated-member
    // resolve) all need the server, and it only starts on the first compile
    public boolean compilationServerEnabled = true;
    public int compilationServerPort;
    public String compilationServerArguments = "";
    public boolean liveTestReporting = true;
  }

  private State state = new State();

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state;
  }

  @Override
  public @Nullable String getSdkName() {
    return StringUtil.nullize(state.sdkName);
  }

  @Override
  public void setSdkName(@Nullable String sdkName) {
    state.sdkName = sdkName;
  }

  @Override
  public String getNekoPath() {
    return StringUtil.notNullize(state.nekoPath);
  }

  @Override
  public void setNekoPath(String path) {
    state.nekoPath = path;
  }

  @Override
  public String getHashlinkPath() {
    return StringUtil.notNullize(state.hashlinkPath);
  }

  @Override
  public void setHashlinkPath(String path) {
    state.hashlinkPath = path;
  }

  @Override
  public String getHaxelibPath() {
    return StringUtil.notNullize(state.haxelibPath);
  }

  @Override
  public void setHaxelibPath(String path) {
    state.haxelibPath = path;
  }

  @Override
  public String getNodePath() {
    return StringUtil.notNullize(state.nodePath);
  }

  @Override
  public void setNodePath(String path) {
    state.nodePath = path;
  }

  @Override
  public String getFlashPlayerPath() {
    return StringUtil.notNullize(state.flashPlayerPath);
  }

  @Override
  public void setFlashPlayerPath(String path) {
    state.flashPlayerPath = path;
  }

  @Override
  public String getFlexSdkName() {
    return StringUtil.notNullize(state.flexSdkName);
  }

  @Override
  public void setFlexSdkName(String name) {
    state.flexSdkName = name;
  }

  @Override
  public boolean isCompilationServerEnabled() {
    return state.compilationServerEnabled;
  }

  @Override
  public void setCompilationServerEnabled(boolean enabled) {
    state.compilationServerEnabled = enabled;
  }

  @Override
  public int getCompilationServerPort() {
    return state.compilationServerPort;
  }

  @Override
  public void setCompilationServerPort(int port) {
    state.compilationServerPort = Math.max(port, 0);
  }

  @Override
  public String getCompilationServerArguments() {
    return StringUtil.notNullize(state.compilationServerArguments);
  }

  @Override
  public void setCompilationServerArguments(String arguments) {
    state.compilationServerArguments = arguments;
  }

  @Override
  public boolean isLiveTestReporting() {
    return state.liveTestReporting;
  }

  @Override
  public void setLiveTestReporting(boolean enabled) {
    state.liveTestReporting = enabled;
  }
}
