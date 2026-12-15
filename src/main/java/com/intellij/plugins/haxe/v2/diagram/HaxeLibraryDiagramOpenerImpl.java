package com.intellij.plugins.haxe.v2.diagram;

import consulo.annotation.component.ExtensionImpl;
import consulo.dataContext.DataContext;
import consulo.project.Project;
import consulo.ui.ex.action.ActionManager;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildtools.libraries.HaxeLibraryDiagramOpener;

/**
 * Opens the library diagram through the platform's own Show Diagram
 * action, handing it a data context that only the library provider answers
 * to, so the platform opens that diagram without asking which one.
 */
// Consulo: the same route the platform's services diagram takes (ShowServicesDiagramAction)
@ExtensionImpl
public final class HaxeLibraryDiagramOpenerImpl implements HaxeLibraryDiagramOpener {

  private static final String SHOW_DIAGRAM_ACTION_ID = "ShowDiagram";
  private static final String PLACE = "HaxeLibraryDiagram";

  @Override
  public void open(Project project, HaxeBuildFile buildFile) {
    AnAction showDiagram = ActionManager.getInstance().getAction(SHOW_DIAGRAM_ACTION_ID);
    if (showDiagram == null) return;
    DataContext context = DataContext.builder()
      .add(Project.KEY, project)
      .add(HaxeLibraryDiagramElement.DATA_KEY, HaxeLibraryDiagramElement.buildFile(buildFile.file().getPath()))
      .build();
    showDiagram.actionPerformed(AnActionEvent.createFromDataContext(PLACE, null, context));
  }
}
