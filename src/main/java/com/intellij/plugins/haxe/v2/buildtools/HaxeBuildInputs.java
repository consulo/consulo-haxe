package com.intellij.plugins.haxe.v2.buildtools;

import consulo.xml.language.XMLLanguage;
import consulo.disposer.Disposable;
import consulo.project.Project;
import consulo.project.content.ProjectRootModificationTracker;
import consulo.component.util.SimpleModificationTracker;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLLanguage;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildSettingsListener;
import consulo.language.psi.PsiModificationTracker;
import consulo.component.messagebus.MessageBusConnection;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * One modification tracker for everything that changes which build files
 * exist or what they compile: a build file registered, added, moved, saved
 * or deleted; a target, section, tests mark, work directory or environment
 * change; a landed evaluation; a library sync; a cache clear. The caches
 * deriving source directories from the build files (resolve contexts, test
 * contexts) depend on {@link #dependencies}: this tracker, the project roots
 * and the hxml and xml PSI, never the whole-PSI counter.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
public final class HaxeBuildInputs implements Disposable {

  private final Project project;
  private final SimpleModificationTracker tracker = new SimpleModificationTracker();

  @Inject
  public HaxeBuildInputs(Project project) {
    this.project = project;
    MessageBusConnection connection = project.getMessageBus().connect(this);
    connection.subscribe(HaxeBuildSettingsListener.TOPIC, new BuildFileSettings());
    connection.subscribe(HaxeBuildEventListener.TOPIC, new BuildFileEvents());
  }

  public static HaxeBuildInputs getInstance(Project project) {
    return project.getService(HaxeBuildInputs.class);
  }

  /** The dependencies of a cache deriving facts from the build files: this tracker, the project roots, the hxml and xml PSI. */
  public Object [] dependencies() {
    PsiModificationTracker psiTracker = PsiModificationTracker.getInstance(project);
    return new Object[]{
      tracker,
      ProjectRootModificationTracker.getInstance(project),
      psiTracker.forLanguage(HXMLLanguage.INSTANCE),
      psiTracker.forLanguage(XMLLanguage.INSTANCE)};
  }

  @Override
  public void dispose() {
  }

  /** The choices that change which build files exist or what they compile. The active file and a pin are read per ask, not cached. */
  private final class BuildFileSettings implements HaxeBuildSettingsListener {
    @Override
    public void stateLoaded() {
      tracker.incModificationCount();
    }

    @Override
    public void buildFilesChanged() {
      tracker.incModificationCount();
    }

    @Override
    public void targetSelected(String buildFilePath) {
      tracker.incModificationCount();
    }

    @Override
    public void sectionSelected(String buildFilePath) {
      tracker.incModificationCount();
    }

    @Override
    public void environmentChanged(String containerId, EnvironmentAspect aspect) {
      tracker.incModificationCount();
    }

    @Override
    public void testsMarkChanged(String containerId) {
      tracker.incModificationCount();
    }

    @Override
    public void workDirectoryChanged(String buildFilePath) {
      tracker.incModificationCount();
    }
  }

  /** The facts that change the build files on disk or their evaluated classpaths. */
  private final class BuildFileEvents implements HaxeBuildEventListener {
    @Override
    public void buildFileContentChanged(String path) {
      tracker.incModificationCount();
    }

    @Override
    public void buildFileAdded(String path) {
      tracker.incModificationCount();
    }

    @Override
    public void buildFileDeleted(String path) {
      tracker.incModificationCount();
    }

    @Override
    public void evaluationLanded(String buildFilePath) {
      tracker.incModificationCount();
    }

    /** The libraries a build reaches, transitive ones included, come from the sync. */
    @Override
    public void librariesSynced() {
      tracker.incModificationCount();
    }

    @Override
    public void derivedCachesCleared() {
      tracker.incModificationCount();
    }
  }
}
