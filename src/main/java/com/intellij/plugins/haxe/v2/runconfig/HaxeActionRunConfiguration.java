package com.intellij.plugins.haxe.v2.runconfig;

import consulo.application.Application;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.process.ExecutionException;
import consulo.execution.executor.Executor;
import consulo.execution.configuration.CommandLineState;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.process.ProcessConsoleType;
import consulo.process.ProcessHandlerBuilderFactory;
import consulo.process.cmd.GeneralCommandLine;
import consulo.execution.configuration.LocatableConfigurationBase;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.configuration.RuntimeConfigurationError;
import consulo.execution.RuntimeConfigurationException;
import consulo.process.ProcessHandler;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.project.Project;
import consulo.util.xml.serializer.InvalidDataException;
import consulo.util.xml.serializer.JDOMExternalizerUtil;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import com.intellij.plugins.haxe.v2.buildtools.*;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.util.io.PathUtil;
import consulo.process.io.BaseOutputReader;
import consulo.util.xml.serializer.WriteExternalException;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.ArrayList;

/**
 * Runs one action of a build file (compile / test / build / a custom action).
 * Stores a REFERENCE (build file path + action name), never a resolved command:
 * the command line re-resolves at launch, so target selection, environment SDK
 * and compilation server settings always apply as currently configured.
 * <p>
 * Consulo: runs on the platform's BasicProgramRunner (upstream's HaxeActionRunner);
 * the settings are a run configuration fragment ({@link HaxeActionRunConfigurationEditor}).
 */
public class HaxeActionRunConfiguration extends LocatableConfigurationBase {

  private static final String BUILD_FILE = "buildFile";
  private static final String ACTION_NAME = "actionName";
  private static final String EXTRA_ARGUMENTS = "extraArguments";

  private String buildFilePath = "";
  private String actionName = "";
  private String extraArguments = "";

  public HaxeActionRunConfiguration(Project project, ConfigurationFactory factory, @Nullable String name) {
    super(project, factory, name);
  }

  public String getBuildFilePath() {
    return buildFilePath;
  }

  public void setBuildFilePath(@Nullable String path) {
    buildFilePath = StringUtil.notNullize(path);
  }

  @Override
  public String getActionName() {
    return actionName;
  }

  public void setActionName(@Nullable String name) {
    actionName = StringUtil.notNullize(name);
  }

  public String getExtraArguments() {
    return extraArguments;
  }

  public void setExtraArguments(@Nullable String arguments) {
    extraArguments = StringUtil.notNullize(arguments);
  }

  @Override
  public List<RunConfigurationFragment<?>> createFragments() {
    return List.of(new HaxeActionRunConfigurationEditor());
  }

  /** Console links resolve inside the action's build (its work directory and classpaths) before the project at large. */
  public GlobalSearchScope getSearchScope() {
    if (StringUtil.isEmptyOrSpaces(buildFilePath)) return GlobalSearchScope.allScope(getProject());
    return HaxeLaunchScopes.forBuildFile(getProject(), buildFilePath);
  }

  @Override
  public void checkConfiguration() throws RuntimeConfigurationException {
    if (StringUtil.isEmptyOrSpaces(buildFilePath)) {
      throw new RuntimeConfigurationError(HaxeBundle.messageValue("haxe.action.config.no.build.file"));
    }
    if (StringUtil.isEmptyOrSpaces(actionName)) {
      throw new RuntimeConfigurationError(HaxeBundle.messageValue("haxe.action.config.no.action"));
    }
    if (resolve() == null) {
      throw new RuntimeConfigurationError(unresolvableMessage());
    }
    String chainProblem = resolveRunBefore().problem();
    if (chainProblem != null) {
      throw new RuntimeConfigurationError(chainProblem);
    }
  }

  @Override
  public @Nullable String suggestedName() {
    if (StringUtil.isEmptyOrSpaces(buildFilePath)) return null;
    return PathUtil.getFileName(buildFilePath) + " " + actionName;
  }

  @Override
  public @Nullable RunProfileState getState(Executor executor, ExecutionEnvironment environment)
    throws ExecutionException {
    HaxeProjectTrust.requireTrustForRun(getProject());
    CommandLineState state = new CommandLineState(environment) {
      @Override
      protected ProcessHandler startProcess() throws ExecutionException {
        HaxeUnsavedDocuments.saveAll();
        HaxeCompileCommands.Resolved resolved = resolve();
        if (resolved == null) {
          throw new ExecutionException(unresolvableMessage());
        }
        HaxeCompileCommands.RunBefore runBefore = resolveRunBefore();
        if (runBefore.problem() != null) {
          throw new ExecutionException(runBefore.problem());
        }
        ProcessHandler processHandler = processHandler(runBefore.actions(), resolved);
        ProcessTerminatedListener.attach(processHandler);
        return processHandler;
      }
    };
    // Consulo: the console's search scope comes from the state's console builder
    // (upstream: SearchScopeProvidingRunProfile.getSearchScope)
    state.setConsoleBuilder(TextConsoleBuilderFactory.getInstance().createBuilder(getProject(), getSearchScope()));
    return state;
  }

  /**
   * A lone command runs as itself. Otherwise the actions running first, then
   * this one unless it is chain-only, each announced in the console; the first
   * failure ends the chain.
   */
  private ProcessHandler processHandler(List<HaxeCompileCommands.NamedAction> before,
                                        HaxeCompileCommands.Resolved resolved) throws ExecutionException {
    if (before.isEmpty() && resolved.chainOnly()) {
      throw new ExecutionException(HaxeBundle.message("haxe.action.config.nothing.to.run", actionName));
    }
    if (before.isEmpty()) return processHandlerFor(resolved);
    List<HaxeChainedProcessHandler.Step> steps = new ArrayList<>();
    for (HaxeCompileCommands.NamedAction action : before) {
      steps.add(step(action.name(), action.resolved()));
    }
    if (!resolved.chainOnly()) steps.add(step(actionName, resolved));
    return new HaxeChainedProcessHandler(steps);
  }

  private HaxeChainedProcessHandler.Step step(String name, HaxeCompileCommands.Resolved resolved) {
    String header = HaxeBundle.message("haxe.action.chain.step", name, resolved.presentable());
    return new HaxeChainedProcessHandler.Step(header, () -> processHandlerFor(resolved));
  }

  private ProcessHandler processHandlerFor(HaxeCompileCommands.Resolved resolved) throws ExecutionException {
    List<String> command =
      HaxeCompileCommands.connectIfEnabled(getProject(), resolved.containerId(), resolved.connectEligible(), resolved.command());
    GeneralCommandLine commandLine =
      HaxeToolCommandLines.interactive(getProject(), resolved.containerId(), command, resolved.workDirectory());
    // Consulo: the PTY upstream's PtyCommandLine gave comes from the handler's console type;
    // a run action wraps the app - long-running, sparse output; the default reader
    // busy-polls it
    return Application.get().getInstance(ProcessHandlerBuilderFactory.class)
      .newBuilder(commandLine)
      .consoleType(ProcessConsoleType.EXTERNAL_EMULATION)
      .colored()
      .killable()
      .readerOptions(BaseOutputReader.Options.forMostlySilentProcess())
      .build();
  }

  /** The referenced action's command as currently configured, or null when it no longer resolves. */
  private HaxeCompileCommands.@Nullable Resolved resolve() {
    return HaxeReadActions.compute(() -> HaxeCompileCommands.resolveAction(getProject(), buildFilePath, actionName, extraArguments));
  }

  private HaxeCompileCommands.RunBefore resolveRunBefore() {
    return HaxeReadActions.compute(() -> HaxeCompileCommands.resolveRunBefore(getProject(), buildFilePath, actionName));
  }

  private String unresolvableMessage() {
    return HaxeBundle.message("haxe.action.config.unresolvable", actionName, PathUtil.getFileName(buildFilePath));
  }

  @Override
  public void readExternal(Element element) throws InvalidDataException {
    super.readExternal(element);
    buildFilePath = StringUtil.notNullize(JDOMExternalizerUtil.readField(element, BUILD_FILE));
    actionName = StringUtil.notNullize(JDOMExternalizerUtil.readField(element, ACTION_NAME));
    extraArguments = StringUtil.notNullize(JDOMExternalizerUtil.readField(element, EXTRA_ARGUMENTS));
  }

  @Override
  public void writeExternal(Element element) throws WriteExternalException {
    super.writeExternal(element);
    JDOMExternalizerUtil.writeField(element, BUILD_FILE, buildFilePath);
    JDOMExternalizerUtil.writeField(element, ACTION_NAME, actionName);
    JDOMExternalizerUtil.writeField(element, EXTRA_ARGUMENTS, extraArguments);
  }
}
