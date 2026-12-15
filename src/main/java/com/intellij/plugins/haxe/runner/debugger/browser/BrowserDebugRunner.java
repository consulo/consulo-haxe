package com.intellij.plugins.haxe.runner.debugger.browser;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.document.FileDocumentManager;
import consulo.execution.configuration.ConfigurationFactory;
import consulo.execution.configuration.ConfigurationType;
import consulo.execution.configuration.ModuleBasedConfiguration;
import consulo.execution.configuration.RunConfiguration;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.runner.ExecutionEnvironmentBuilder;
import consulo.execution.ui.RunContentDescriptor;
import consulo.module.Module;
import consulo.process.ExecutionException;
import consulo.project.Project;
import consulo.util.xml.serializer.InvalidDataException;
import org.jdom.Element;
import org.jspecify.annotations.Nullable;

/**
 * Debug for {@link BrowserRunConfiguration}: hands the page to
 * consulo-javascript's browser debugger ("JavaScript Debug"), which drives
 * the browser through the Consulo browser extension; breakpoints in .hx
 * files bind through the compiler's source maps
 * ({@code HaxeSourceMappedBreakpointTypeProvider}).
 * <p>
 * Consulo: replaces upstream's vscode-debug-adapter lane (BrowserDebugBackend
 * with firefox / js-debug adapters downloaded on demand), which is not used.
 * The JavaScript Debug session runs in its own content tab.
 */
@ExtensionImpl
public class BrowserDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "HaxeBrowserDebugRunner";
  /** consulo-javascript's browser debug configuration type. */
  private static final String JAVASCRIPT_BROWSER_TYPE_ID = "JavaScriptBrowserConfigurationType";
  /** Its legacy-state field holding the page URL (JavaScriptBrowserConfigurationLegacyState.URL). */
  private static final String JAVASCRIPT_BROWSER_URL_OPTION = "URL";

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof BrowserRunConfiguration;
  }

  @Override
  protected @Nullable RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    BrowserRunConfiguration configuration = (BrowserRunConfiguration)env.getRunProfile();
    Module module = configuration.requireModule();
    String url = configuration.resolvePageUrl();

    FileDocumentManager.getInstance().saveAllDocuments();

    RunConfiguration javaScriptConfiguration = javaScriptBrowserConfiguration(project, configuration.getName(), url, module);
    ExecutionEnvironmentBuilder.create(project, env.getExecutor(), javaScriptConfiguration).buildAndExecute();
    return null;
  }

  /**
   * A transient JavaScript Debug configuration for the page.
   * <p>
   * Consulo: consulo-javascript does not export its configuration class, so
   * the URL goes in through the configuration's (legacy) persisted state.
   */
  private static RunConfiguration javaScriptBrowserConfiguration(Project project, String name, String url, Module module)
    throws ExecutionException {
    ConfigurationType type = Application.get().getExtensionPoint(ConfigurationType.class)
      .findFirstSafe(candidate -> JAVASCRIPT_BROWSER_TYPE_ID.equals(candidate.getId()));
    if (type == null || type.getConfigurationFactories().length == 0) {
      throw new ExecutionException(HaxeDebuggerBundle.message("browser.runner.javascript.debugger.missing"));
    }
    ConfigurationFactory factory = type.getConfigurationFactories()[0];
    RunConfiguration javaScriptConfiguration = factory.createTemplateConfiguration(project);
    javaScriptConfiguration.setName(name);
    Element state = new Element("configuration");
    Element urlOption = new Element("option");
    urlOption.setAttribute("name", JAVASCRIPT_BROWSER_URL_OPTION);
    urlOption.setAttribute("value", url);
    state.addContent(urlOption);
    try {
      javaScriptConfiguration.readExternal(state);
    }
    catch (InvalidDataException e) {
      throw new ExecutionException(e.getMessage(), e);
    }
    if (javaScriptConfiguration instanceof ModuleBasedConfiguration<?> moduleBased) {
      moduleBased.setModule(module);
    }
    return javaScriptConfiguration;
  }
}
