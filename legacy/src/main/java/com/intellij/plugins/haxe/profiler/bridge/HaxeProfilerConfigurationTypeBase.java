package com.intellij.plugins.haxe.profiler.bridge;

import consulo.execution.RunManager;
import consulo.execution.RunnerAndConfigurationSettings;
import consulo.execution.configuration.RunProfile;
import consulo.application.AllIcons;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import com.intellij.plugins.haxe.profiler.HaxeProfilableRunConfiguration;
import consulo.execution.profiler.AttachableTargetProcess;
import consulo.execution.profiler.ProfilerProcess;
import consulo.execution.profiler.configuration.ProfilerAttacher;
import consulo.execution.profiler.configuration.ProfilerConfigurationState;
import com.intellij.profiler.api.configurations.ProfilerConfigurationType;
import consulo.execution.profiler.configuration.ProfilerStarter;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;
import org.jetbrains.concurrency.Promise;
import org.jetbrains.concurrency.Promises;

import javax.swing.Icon;

/**
 * The shape every Haxe entry of the IU Run-with-Profiler executor shares:
 * the platform's profiler icon, the Haxe settings group, a state persisted
 * as one element carrying its display name, a starter gated on the run
 * configuration's lane and readiness, and no attach-to-running (every lane's
 * collection starts with the process). Subclasses contribute the id, the
 * display name, their state and settings form.
 */
public abstract class HaxeProfilerConfigurationTypeBase<S extends ProfilerConfigurationState>
  implements ProfilerConfigurationType<S> {

  private static final String NAME_ATTRIBUTE = "name";

  /** The run-configuration lane this profiler entry serves. */
  protected abstract HaxeProfilableRunConfiguration.Lane lane();

  /** The name of the element the state persists as. */
  protected abstract String stateElementName();

  /** Reads the type's own settings into {@code state}, a template already carrying the display name. */
  protected void readSettings(S state, Element element) {
  }

  /** Writes the type's own settings next to the display name. */
  protected void writeSettings(S state, Element element) {
  }

  @Override
  public final Icon getIcon() {
    // the same icon the Run with Profiler button carries
    return AllIcons.Actions.Profile;
  }

  @Override
  public final String getLanguageSettingsGroup() {
    return HaxeProfilerBundle.message("haxe.profiler.settings.group");
  }

  @Override
  public final boolean isAvailable() {
    return true;
  }

  @Override
  public final @Nullable String getHelpTopic() {
    return null;
  }

  @Override
  public final S readState(Element element) {
    S state = getTemplateState();
    String name = element.getAttributeValue(NAME_ATTRIBUTE);
    if (name != null) state.setDisplayName(name);
    readSettings(state, element);
    return state;
  }

  @Override
  public final Element writeState(S state) {
    Element element = new Element(stateElementName());
    element.setAttribute(NAME_ATTRIBUTE, state.getDisplayName());
    writeSettings(state, element);
    return element;
  }

  @Override
  public final ProfilerStarter createStarter(S state) {
    HaxeProfilableRunConfiguration.Lane lane = lane();
    return new ProfilerStarter() {
      /** Drives the run widget's profiler BUTTON: enabled only while the SELECTED configuration is profilable. */
      @Override
      public boolean isApplicable(Project project) {
        RunnerAndConfigurationSettings selected = RunManager.getInstance(project).getSelectedConfiguration();
        return selected != null && canRun(selected.getConfiguration());
      }

      /**
       * The launch-time gate: the lane keeps this entry off other targets'
       * runs, and the readiness gate is false while indexing and when a
       * target switch left the configuration stale.
       */
      @Override
      public boolean canRun(RunProfile profile) {
        return profile instanceof HaxeProfilableRunConfiguration configuration
               && configuration.profilingLane() == lane
               && configuration.isProfilingReady();
      }
    };
  }

  @Override
  public final ProfilerAttacher createAttacher(S state) {
    return new ProfilerAttacher() {
      @Override
      public Promise<ProfilerProcess<AttachableTargetProcess>> attachTo(AttachableTargetProcess process,
                                                                                 Project project) {
        return Promises.rejectedPromise(HaxeProfilerBundle.message("haxe.profiler.attach.unsupported"));
      }
    };
  }
}
