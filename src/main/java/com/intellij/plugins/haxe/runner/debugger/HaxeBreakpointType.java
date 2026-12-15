/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.runner.debugger;

import com.intellij.plugins.haxe.HaxeBundle;
import consulo.annotation.component.ExtensionImpl;
import consulo.execution.debug.XDebuggerUtil;
import consulo.execution.debug.breakpoint.XBreakpointProperties;
import consulo.execution.debug.breakpoint.ui.XBreakpointGroupingRule;
import consulo.execution.debug.breakpoint.XLineBreakpoint;
import consulo.execution.debug.breakpoint.XLineBreakpointType;
import consulo.execution.debug.evaluation.XDebuggerEditorsProvider;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.inject.Inject;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Line breakpoints in Haxe sources, shared by every Haxe debug target.
 * <p>
 * Consulo: which files take it is decided by {@link HaxeBreakpointTypeResolver}.
 */
@ExtensionImpl
public class HaxeBreakpointType extends XLineBreakpointType<XBreakpointProperties> {
  private final XDebuggerEditorsProvider myEditorProvider = new HaxeDebuggerEditorsProvider();

  public static HaxeBreakpointType getInstance() {
    return EXTENSION_POINT_NAME.findExtensionOrFail(HaxeBreakpointType.class);
  }

  @Inject
  protected HaxeBreakpointType() {
    super("Haxe", HaxeBundle.message("haxe.break.point.title"));
  }

  @Override
  public @Nullable XBreakpointProperties createBreakpointProperties(VirtualFile file, int line) {
    return null;
  }

  @Override
  public List<XBreakpointGroupingRule<XLineBreakpoint<XBreakpointProperties>, ?>> getGroupingRules() {
    return XDebuggerUtil.getInstance().getGroupingByFileRuleAsList();
  }

  @Override
  public String getBreakpointsDialogHelpTopic() {
    return "reference.dialogs.breakpoints";
  }

  @Override
  public XDebuggerEditorsProvider getEditorsProvider(XLineBreakpoint<XBreakpointProperties> breakpoint, Project project) {
    return myEditorProvider;
  }
}
