package com.intellij.plugins.haxe.ide.documentation.settings;

import consulo.application.ApplicationManager;
import consulo.component.persist.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import consulo.component.persist.State;
import consulo.component.persist.Storage;

/**
 * Editor behavior inside doc comments, all opt-out: code fence injection,
 * markup highlighting (tags and inline code), tag completion and the
 * enter-key indentation continuation.
 */
@Service(Service.Level.APP)
@State(name = "HaxeDocSettings", storages = @Storage("haxe-docs.xml"))
public final class HaxeDocSettings implements PersistentStateComponent<HaxeDocSettings.State> {

  public static final class State {
    public boolean injectCodeFences = true;
    public boolean highlightDocMarkup = true;
    public boolean completeDocTags = true;
    public boolean enterKeepsIndentation = true;
  }

  private State state = new State();

  public static HaxeDocSettings getInstance() {
    return ApplicationManager.getApplication().getService(HaxeDocSettings.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    this.state = state;
  }
}
