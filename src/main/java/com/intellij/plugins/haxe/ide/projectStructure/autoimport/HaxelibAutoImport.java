package com.intellij.plugins.haxe.ide.projectStructure.autoimport;

import consulo.disposer.Disposable;

import consulo.ide.impl.idea.openapi.externalSystem.model.ProjectSystemId;
import consulo.module.Module;
import consulo.ide.impl.idea.openapi.module.ModuleUtil;
import consulo.project.Project;
import consulo.ide.impl.idea.openapi.util.Disposer;
import com.intellij.plugins.haxe.config.HaxeConfiguration;
import com.intellij.plugins.haxe.haxelib.HaxelibProjectUpdater;
import com.intellij.plugins.haxe.ide.module.HaxeModuleSettings;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;

import java.util.*;
import java.util.stream.Collectors;
import consulo.disposer.Disposer;
import consulo.externalSystem.autoimport.ExternalSystemProjectAware;
import consulo.externalSystem.autoimport.ExternalSystemProjectId;
import consulo.externalSystem.autoimport.ExternalSystemProjectListener;
import consulo.externalSystem.autoimport.ExternalSystemProjectReloadContext;
import consulo.externalSystem.autoimport.ExternalSystemRefreshStatus;
import consulo.externalSystem.autoimport.ExternalSystemSettingsFilesModificationContext;
import consulo.externalSystem.autoimport.ExternalSystemSettingsFilesReloadContext;
import consulo.externalSystem.model.ProjectSystemId;

public class HaxelibAutoImport implements ExternalSystemProjectAware, Disposable {

  private static final  ProjectSystemId mySystemId = new ProjectSystemId("Haxelib");
  public static final ExternalSystemProjectId mySystemProjectId = new ExternalSystemProjectId(mySystemId, "Haxelib");
  private  Project project;
  private List<ExternalSystemProjectListener> myListeners = new ArrayList<>();

  public HaxelibAutoImport(Project project) {
    this.project = project;
  }

  @Override
  public ExternalSystemProjectId getProjectId() {
    return mySystemProjectId;
  }

  @Override
  public Set<String> getSettingsFiles() {
    Collection<Module> modules = ModuleUtil.getModulesOfType(project, HaxeModuleType.getInstance());
    return modules.stream()
      .map(HaxeModuleSettings::getInstance)
      .map(this::getBuildConfigFile)
      .filter(Objects::nonNull)
      .collect(Collectors.toSet());

  }

  private String getBuildConfigFile(HaxeModuleSettings settings) {
    HaxeConfiguration configuration = settings.getBuildConfiguration();
    return switch (configuration) {
      case OPENFL -> settings.getOpenFLPath();
      case HXML -> settings.getHxmlPath();
      case NMML -> settings.getNmmlPath();
      default -> null;
    };
  }

  @Override
  public boolean isIgnoredSettingsFileEvent(String path, ExternalSystemSettingsFilesModificationContext context) {
    // TODO: this "if" is just an attempt to prevent Project reload from marking settings files as changed when reloaded
    if(context.getReloadStatus() == ExternalSystemSettingsFilesModificationContext.ReloadStatus.IDLE) {
      Set<String> files = getSettingsFiles();
      if (files.contains(path)) {
        return false;
      }
    }
    return true;
  }

  @Override
  public void reloadProject(ExternalSystemProjectReloadContext context) {
    if(context.isExplicitReload() || settingsFilesChanged(context.getSettingsFilesContext())) {

      myListeners.forEach(ExternalSystemProjectListener::onProjectReloadStart);

      HaxelibProjectUpdater instance = HaxelibProjectUpdater.INSTANCE;
      HaxelibProjectUpdater.ProjectTracker tracker = instance.findProjectTracker(project);
      clearHaxelibCaches();

      if (tracker != null) {
        tracker.getCache().clear();
        instance.synchronizeClasspaths(tracker);
      }

      myListeners.forEach(l -> l.onProjectReloadFinish(ExternalSystemRefreshStatus.SUCCESS));
    }
  }

  private boolean settingsFilesChanged(ExternalSystemSettingsFilesReloadContext modifications) {
    return !(modifications.getCreated().isEmpty() && modifications.getDeleted().isEmpty() && modifications.getUpdated().isEmpty());
  }

  private void clearHaxelibCaches() {
    Collection<Module> modules = ModuleUtil.getModulesOfType(project, HaxeModuleType.getInstance());
    modules.forEach(module ->  HaxelibProjectUpdater.getLibraryCache(module).reload());
  }
  @Override
  public void subscribe(ExternalSystemProjectListener listener, Disposable disposable) {
    Disposer.register(disposable, this);
    myListeners.add(listener);
  }

  @Override
  public void dispose() {
    myListeners.clear();
    project = null;
  }
}
