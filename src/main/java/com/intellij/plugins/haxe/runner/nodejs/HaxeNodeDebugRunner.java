/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.runner.nodejs;

import com.github.kklisura.cdt.services.impl.ChromeDevToolsServiceImpl;
import com.intellij.plugins.haxe.runner.debugger.dap.ide.DapExecutableRunConfigurationBase;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.FileDocumentManager;
import consulo.execution.DefaultExecutionResult;
import consulo.execution.configuration.RunProfile;
import consulo.execution.configuration.RunProfileState;
import consulo.execution.debug.DefaultDebugExecutor;
import consulo.execution.debug.XDebugProcess;
import consulo.execution.debug.XDebugProcessStarter;
import consulo.execution.debug.XDebugSession;
import consulo.execution.debug.XDebuggerManager;
import consulo.execution.process.ProcessTerminatedListener;
import consulo.execution.runner.DefaultProgramRunner;
import consulo.execution.runner.ExecutionEnvironment;
import consulo.execution.ui.RunContentDescriptor;
import consulo.execution.ui.console.ConsoleView;
import consulo.execution.ui.console.ConsoleViewContentType;
import consulo.execution.ui.console.TextConsoleBuilderFactory;
import consulo.javascript.debugger.cdt.ChromeDevToolsFactory;
import consulo.process.ExecutionException;
import consulo.process.ProcessHandler;
import consulo.process.ProcessOutputTypes;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.event.ProcessEvent;
import consulo.process.event.ProcessListener;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import consulo.util.io.NetUtil;
import consulo.util.lang.ExceptionUtil;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Debug for {@link NodeRunConfiguration}: node runs the script with
 * {@code --inspect-brk}, announces its inspector's WebSocket URL on stderr,
 * and the session connects to it (as consulo-nodejs's own runner does).
 */
@ExtensionImpl
public class HaxeNodeDebugRunner extends DefaultProgramRunner {
  public static final String RUNNER_ID = "HaxeNodeDebugRunner";
  private static final Pattern CONNECT_PATTERN = Pattern.compile("wss?://(?:\\[[0-9a-fA-F:]+\\]|[^/\\s:]+):\\d+/[^/\\s]+");

  @Override
  public String getRunnerId() {
    return RUNNER_ID;
  }

  @Override
  public boolean canRun(String executorId, RunProfile profile) {
    return DefaultDebugExecutor.EXECUTOR_ID.equals(executorId) && profile instanceof NodeRunConfiguration;
  }

  @Override
  protected RunContentDescriptor doExecute(RunProfileState state, ExecutionEnvironment env) throws ExecutionException {
    Project project = env.getProject();
    NodeRunConfiguration configuration = (NodeRunConfiguration)env.getRunProfile();
    configuration.requireModule();

    FileDocumentManager.getInstance().saveAllDocuments();

    int inspectorPort;
    try {
      inspectorPort = NetUtil.findAvailableSocketPort();
    }
    catch (IOException e) {
      throw new ExecutionException(e);
    }

    GeneralCommandLine commandLine = configuration.createCommandLine();
    // a node option: before the script and its arguments
    commandLine.getParametersList().addAt(0, "--inspect-brk=127.0.0.1:" + inspectorPort);
    ProcessHandler processHandler = DapExecutableRunConfigurationBase.startProcessHandler(commandLine);
    ProcessTerminatedListener.attach(processHandler, project);

    ConsoleView console = TextConsoleBuilderFactory.getInstance().createBuilder(project).getConsole();
    console.attachToProcess(processHandler);
    DefaultExecutionResult result = new DefaultExecutionResult(console, processHandler);

    XDebugSession session = XDebuggerManager.getInstance(project).startSession(env, new XDebugProcessStarter() {
      @Override
      public XDebugProcess start(XDebugSession session) throws ExecutionException {
        HaxeNodeDebugProcess process = new HaxeNodeDebugProcess(session, result);
        processHandler.addProcessListener(new ProcessListener() {
          @Override
          public void onTextAvailable(ProcessEvent event, Key outputType) {
            if (outputType != ProcessOutputTypes.STDERR) return;
            Matcher matcher = CONNECT_PATTERN.matcher(event.getText());
            if (!matcher.find()) return;
            processHandler.removeProcessListener(this);
            try {
              ChromeDevToolsServiceImpl tools = ChromeDevToolsFactory.create(new HaxeNodeWebSocketConnection(matcher.group()));
              tools.getRuntime().enable();
              tools.getDebugger().enable();
              process.initTools(tools);
            }
            catch (Exception e) {
              console.print(ExceptionUtil.getThrowableText(e), ConsoleViewContentType.ERROR_OUTPUT);
            }
          }
        });
        return process;
      }
    });
    return session.getRunContentDescriptor();
  }
}
