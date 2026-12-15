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
package com.intellij.plugins.haxe.config.sdk.ui;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.disposer.Disposable;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.ui.CheckBox;
import consulo.ui.Component;
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.VerticalLayout;
import consulo.ui.util.FormBuilder;
import consulo.util.io.FileUtil;
import org.jspecify.annotations.Nullable;

/**
 * The Haxe SDK's additional settings page: the haxelib tool, then the
 * runtimes builds run on (Neko, HashLink, NodeJS). Values persist in
 * {@link com.intellij.plugins.haxe.config.sdk.HaxeSdkData}; the configurable moves
 * them through the accessors.
 * <p>
 * Consulo: Java + Consulo UI port of upstream's Kotlin UI DSL panel. No Flash player / Flex SDK fields -
 * the Flash/AIR support lives in legacy/.
 */
public final class HaxeAdditionalConfigurablePanel {
  private final FileChooserTextBoxBuilder.Controller myHaxelibField;
  private final FileChooserTextBoxBuilder.Controller myNekoField;
  private final FileChooserTextBoxBuilder.Controller myHlField;
  private final FileChooserTextBoxBuilder.Controller myNodeField;
  private final CheckBox myRemoveDuplicatesCheckBox;
  private final Component myPanel;

  @RequiredUIAccess
  public HaxeAdditionalConfigurablePanel(Disposable uiDisposable) {
    myHaxelibField = executableField(uiDisposable, "haxe.build.tools.haxelib.chooser.title");
    myNekoField = executableField(uiDisposable, "haxe.build.tools.neko.chooser.title");
    myHlField = executableField(uiDisposable, "haxe.build.tools.hashlink.chooser.title");
    myNodeField = executableField(uiDisposable, "haxe.build.tools.node.chooser.title");
    myRemoveDuplicatesCheckBox = CheckBox.create(HaxeBundle.messageValue("sdk.completion.remove.duplicates"));

    HaxeRuntimeSettingsControls.warnUnlessFile(myHaxelibField.getComponent(), uiDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myNekoField.getComponent(), "neko", uiDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myHlField.getComponent(), "hl", uiDisposable);
    HaxeRuntimeSettingsControls.warnUnlessRunnable(myNodeField.getComponent(), "node", uiDisposable);

    FormBuilder runtimes = FormBuilder.create()
      .addLabeled(HaxeBundle.messageValue("neko.executable"), myNekoField.getComponent())
      .addLabeled(HaxeBundle.messageValue("hl.executable"), myHlField.getComponent())
      .addLabeled(HaxeBundle.messageValue("node.executable"), myNodeField.getComponent());

    VerticalLayout root = VerticalLayout.create();
    root.add(FormBuilder.create().addLabeled(HaxeBundle.messageValue("haxelib.executable"), myHaxelibField.getComponent()).build());
    root.add(Label.create(HaxeBundle.messageValue("sdk.runtimes.section")));
    root.add(runtimes.build());
    root.add(Label.create(HaxeBundle.messageValue("sdk.completion.section")));
    root.add(myRemoveDuplicatesCheckBox);
    root.add(Label.create(HaxeBundle.messageValue("sdk.completion.remove.duplicates.comment")));
    myPanel = root;
  }

  @RequiredUIAccess
  private static FileChooserTextBoxBuilder.Controller executableField(Disposable uiDisposable, String chooserTitleKey) {
    return HaxeRuntimeSettingsControls.executableField(uiDisposable, HaxeBundle.messageValue(chooserTitleKey));
  }

  public Component getPanel() {
    return myPanel;
  }

  /** Shows what the empty fields inherit (bundled haxelib, PATH-detected runtimes) as grayed empty text. */
  @RequiredUIAccess
  public void setInheritedDefaults(@Nullable String haxelib, @Nullable String neko, @Nullable String hashlink, @Nullable String node) {
    HaxeRuntimeSettingsControls.setInheritedDefault(myHaxelibField, haxelib);
    HaxeRuntimeSettingsControls.setInheritedDefault(myNekoField, neko);
    HaxeRuntimeSettingsControls.setInheritedDefault(myHlField, hashlink);
    HaxeRuntimeSettingsControls.setInheritedDefault(myNodeField, node);
  }

  @RequiredUIAccess
  public void setHaxelibPath(String path) {
    myHaxelibField.setValue(FileUtil.toSystemDependentName(path));
  }

  public String getHaxelibPath() {
    return FileUtil.toSystemIndependentName(myHaxelibField.getValue().trim());
  }

  @RequiredUIAccess
  public void setNekoBinPath(String path) {
    myNekoField.setValue(FileUtil.toSystemDependentName(path));
  }

  public String getNekoBinPath() {
    return FileUtil.toSystemIndependentName(myNekoField.getValue().trim());
  }

  @RequiredUIAccess
  public void setHlBinPath(String path) {
    myHlField.setValue(FileUtil.toSystemDependentName(path));
  }

  public String getHlBinPath() {
    return FileUtil.toSystemIndependentName(myHlField.getValue().trim());
  }

  @RequiredUIAccess
  public void setNodeBinPath(String path) {
    myNodeField.setValue(FileUtil.toSystemDependentName(path));
  }

  public String getNodeBinPath() {
    return FileUtil.toSystemIndependentName(myNodeField.getValue().trim());
  }





  @RequiredUIAccess
  public void setRemoveCompletionDuplicatesFlag(boolean state) {
    myRemoveDuplicatesCheckBox.setValue(state);
  }

  public boolean getRemoveCompletionDuplicatesFlag() {
    return myRemoveDuplicatesCheckBox.getValueOrError();
  }
}
