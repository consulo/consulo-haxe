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
package com.intellij.plugins.haxe.runner.debugger.browser;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.disposer.Disposable;
import consulo.execution.configuration.fragment.RunConfigurationFragment;
import consulo.execution.configuration.fragment.RunConfigurationFragmentEditor;
import consulo.execution.configuration.fragment.RunConfigurationFragmentLayout;
import consulo.execution.configuration.fragment.StandardRunConfigurationFragmentOrder;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.ComboBox;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.webBrowser.WebBrowser;
import consulo.webBrowser.WebBrowserManager;

import java.util.ArrayList;
import java.util.List;

/**
 * The settings of a {@link BrowserRunConfiguration}: the browser, and either
 * the content directory the IDE's built-in web server serves or the URL of
 * the user's own server.
 * <p>
 * Consulo: a run configuration fragment instead of upstream's
 * BrowserRunConfigurationEditor; the adapter status and the node override
 * rows are gone with the vscode debug adapters.
 */
public class BrowserFragment implements RunConfigurationFragment<BrowserRunConfiguration> {
  /** The "default browser" entry of the browser chooser. */
  private static final String DEFAULT_BROWSER = "";

  @Override
  public String getId() {
    return "haxeBrowser";
  }

  @Override
  public LocalizeValue getName() {
    return HaxeDebuggerBundle.messageValue("browser.runner.editor.browser");
  }

  @Override
  public int getOrder() {
    return StandardRunConfigurationFragmentOrder.FIRST;
  }

  @Override
  public boolean isRemovable() {
    return false;
  }

  @RequiredUIAccess
  @Override
  public RunConfigurationFragmentEditor<BrowserRunConfiguration> createEditor(Project project, Disposable parent) {
    List<String> browserIds = new ArrayList<>();
    browserIds.add(DEFAULT_BROWSER);
    for (WebBrowser browser : WebBrowserManager.getInstance().getActiveBrowsers()) {
      browserIds.add(browser.getId().toString());
    }
    ComboBox<String> browserCombo = ComboBox.create(browserIds);
    browserCombo.setTextRenderer(id -> {
      WebBrowser browser = id == null || id.isEmpty() ? null : WebBrowserManager.getInstance().findBrowserById(id);
      return browser != null ? LocalizeValue.of(browser.getName()) : HaxeDebuggerBundle.messageValue("browser.runner.editor.default.browser");
    });
    CheckBox serveContent = CheckBox.create(HaxeDebuggerBundle.messageValue("browser.runner.editor.serve"));
    FileChooserTextBoxBuilder.Controller contentRootField = FileChooserTextBoxBuilder.create(project)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFolderDescriptor())
      .uiDisposable(parent)
      .build();
    TextBox urlField = TextBox.create();
    serveContent.addValueListener(event -> urlField.setEnabled(!serveContent.getValueOrError()));

    return new RunConfigurationFragmentEditor<>() {
      @RequiredUIAccess
      @Override
      public void addRows(RunConfigurationFragmentLayout layout) {
        layout.addLabeled(HaxeDebuggerBundle.messageValue("browser.runner.editor.browser"), browserCombo);
        layout.addUnlabeled(serveContent);
        layout.addLabeled(HaxeDebuggerBundle.messageValue("browser.runner.editor.content.root"), contentRootField.getComponent());
        layout.addLabeled(HaxeDebuggerBundle.messageValue("browser.runner.editor.url"), urlField);
      }

      @RequiredUIAccess
      @Override
      public void reset(BrowserRunConfiguration configuration) {
        String browserId = configuration.getBrowserId();
        browserCombo.setValue(browserIds.contains(browserId) ? browserId : DEFAULT_BROWSER);
        serveContent.setValue(configuration.isServeContent());
        contentRootField.setValue(configuration.getContentRoot());
        urlField.setValue(configuration.getUrl());
        urlField.setEnabled(!configuration.isServeContent());
      }

      @RequiredUIAccess
      @Override
      public void apply(BrowserRunConfiguration configuration) {
        configuration.setBrowserId(browserCombo.getValue());
        configuration.setServeContent(serveContent.getValueOrError());
        configuration.setContentRoot(contentRootField.getValue());
        configuration.setUrl(urlField.getValue());
      }
    };
  }
}
