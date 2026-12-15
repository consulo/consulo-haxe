package com.intellij.plugins.haxe.v2.diagram;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.component.util.ModificationTracker;
import consulo.diagram.AbstractDiagramVisibilityManager;
import consulo.diagram.DiagramCategory;
import consulo.diagram.DiagramDataModel;
import consulo.diagram.DiagramElementManager;
import consulo.diagram.DiagramExtras;
import consulo.diagram.DiagramNodeContentManager;
import consulo.diagram.DiagramProvider;
import consulo.diagram.DiagramRelationshipInfo;
import consulo.diagram.DiagramRelationshipManager;
import consulo.diagram.DiagramVfsResolver;
import consulo.diagram.DiagramVisibilityManager;
import consulo.diagram.VisibilityLevel;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/**
 * The diagram provider for a build file's project diagram: the build
 * file as the root, the hxml files it includes, arrows to the libraries each
 * file declares and from each library to what its haxelib.json requires.
 */
@ExtensionImpl
public final class HaxeLibraryDiagramProvider extends DiagramProvider<HaxeLibraryDiagramElement> {

  public static final String ID = "HaxeLibraryDependencies";

  private final HaxeLibraryDiagramElementManager elementManager = new HaxeLibraryDiagramElementManager();
  private final HaxeLibraryDiagramVfsResolver vfsResolver = new HaxeLibraryDiagramVfsResolver();
  private final HaxeLibraryDiagramExtras extras = new HaxeLibraryDiagramExtras();
  private final HaxeLibraryDiagramContentManager contentManager = new HaxeLibraryDiagramContentManager();

  /** No visibility levels: every node is shown. */
  private final DiagramVisibilityManager visibilityManager = new AbstractDiagramVisibilityManager() {
    @Override
    public VisibilityLevel[] getVisibilityLevels() {
      return VisibilityLevel.EMPTY_ARRAY;
    }

    @Override
    public @Nullable VisibilityLevel getVisibilityLevel(Object element) {
      return null;
    }

    @Override
    public Comparator<VisibilityLevel> getComparator() {
      return VisibilityLevel.DUMMY_COMPARATOR;
    }
  };

  /** The edges carry their own relationship; nothing is derived between arbitrary node pairs. */
  private final DiagramRelationshipManager<HaxeLibraryDiagramElement> relationshipManager = new DiagramRelationshipManager<>() {
    @Override
    public @Nullable DiagramRelationshipInfo getDependencyInfo(HaxeLibraryDiagramElement e1,
                                                               HaxeLibraryDiagramElement e2,
                                                               DiagramCategory category) {
      return null;
    }

    @Override
    public DiagramCategory[] getContentCategories() {
      return DiagramCategory.EMPTY_ARRAY;
    }
  };

  public HaxeLibraryDiagramProvider() {
    elementManager.setDiagramProvider(this);
  }

  @Override
  public String getID() {
    return ID;
  }

  @RequiredReadAction
  @Override
  public DiagramDataModel<HaxeLibraryDiagramElement> createDataModel(Project project,
                                                                     @Nullable HaxeLibraryDiagramElement element,
                                                                     @Nullable VirtualFile file) {
    return new HaxeLibraryDiagramDataModel(project, this, elementManager, element);
  }

  @Override
  public ModificationTracker getModificationTracker(Project project) {
    return ModificationTracker.EVER_CHANGED;
  }

  @Override
  public DiagramVisibilityManager getVisibilityManager() {
    return visibilityManager;
  }

  @Override
  public DiagramNodeContentManager getNodeContentManager() {
    return contentManager;
  }

  @Override
  public DiagramElementManager<HaxeLibraryDiagramElement> getElementManager() {
    return elementManager;
  }

  @Override
  public DiagramVfsResolver<HaxeLibraryDiagramElement> getVfsResolver() {
    return vfsResolver;
  }

  @Override
  public DiagramExtras<HaxeLibraryDiagramElement> getExtras() {
    return extras;
  }

  @Override
  public DiagramRelationshipManager<HaxeLibraryDiagramElement> getRelationshipManager() {
    return relationshipManager;
  }
}
