package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.haxelib.HaxelibRepositoryLayout;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeActiveBuildFileStore;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeEnvironmentStore;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeTargetSelectionStore;
import consulo.application.Application;
import consulo.content.base.ExcludedContentFolderTypeProvider;
import consulo.language.content.ProductionContentFolderTypeProvider;
import consulo.logging.Logger;
import consulo.module.content.layer.ContentEntry;
import consulo.project.Project;
import consulo.project.startup.StartupManager;
import consulo.virtualFileSystem.LocalFileSystem;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * The generation steps every template shares: the src root, file writing,
 * the project-local haxelib repository, and the v2 store wiring that makes
 * the tool window open configured - the active build file, its container's
 * compile command and, for lime-family projects, the selected target.
 * <p>
 * Consulo: files are written to disk while the module is created (the
 * wizard's processor runs under a read action); the stores are wired once
 * the project is open, when the build file is in the VFS.
 */
public final class HaxeTemplateScaffold {
  private static final Logger LOG = Logger.getInstance(HaxeTemplateScaffold.class);

  private HaxeTemplateScaffold() {
  }

  /** Marks {@code src} as the module's source root and creates it. */
  public static void addSourceRoot(ContentEntry contentEntry, Path contentRoot) {
    contentEntry.addFolder(contentEntry.getUrl() + "/" + HaxeTemplateFiles.SOURCE_DIR, ProductionContentFolderTypeProvider.getInstance());
    try {
      Files.createDirectories(contentRoot.resolve(HaxeTemplateFiles.SOURCE_DIR));
    }
    catch (IOException e) {
      LOG.warn("Cannot create the source root in " + contentRoot, e);
    }
  }

  /** Writes the template's files (paths relative to the content root, parent dirs created). */
  public static void writeFiles(Path contentRoot, Map<String, String> files) throws IOException {
    for (Map.Entry<String, String> file : files.entrySet()) {
      Path target = contentRoot.resolve(file.getKey());
      Path parent = target.getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
    }
  }

  /**
   * Creates the project-local haxelib repository: an empty {@code .haxelib}
   * directory in the content root - the haxelib binary uses it as the
   * repository for every command run inside the project (what
   * {@code haxelib newrepo} creates). Excluded from the module: its content
   * is installed libraries, not sources.
   */
  public static void createLocalHaxelibRepo(ContentEntry contentEntry, Path contentRoot) {
    String name = HaxelibRepositoryLayout.LOCAL_REPOSITORY_DIR_NAME;
    try {
      Files.createDirectories(contentRoot.resolve(name));
    }
    catch (IOException e) {
      LOG.warn("Cannot create the local haxelib repository in " + contentRoot, e);
      return;
    }
    contentEntry.addFolder(contentEntry.getUrl() + "/" + name, ExcludedContentFolderTypeProvider.getInstance());
  }

  /**
   * Once the project is open: the generated build file becomes the project's
   * active build file (unless one is set) and its container's compile
   * command (unless one is set), with the target selection stored when
   * {@code targetId} is given.
   *
   * @param containerId the module the build file belongs to
   */
  public static void registerBuildFile(Project project, String containerId, Path buildFile, @Nullable String targetId) {
    StartupManager.getInstance(project).runAfterOpened((openedProject, uiAccess) ->
      Application.get().executeOnPooledThread(() -> {
        if (openedProject.isDisposed()) {
          return;
        }
        VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(buildFile);
        if (file == null) {
          return;
        }
        HaxeActiveBuildFileStore activeStore = HaxeActiveBuildFileStore.getInstance(openedProject);
        if (activeStore.getActiveFilePath() == null) {
          activeStore.setActiveFile(file.getPath());
        }
        if (targetId != null) {
          HaxeTargetSelectionStore.getInstance(openedProject).setSelectedTargetId(file, targetId);
        }
        // a fresh project should build out of the box: default the container's
        // Compile command to the generated build file's default action
        // (plain `haxe file.hxml` / `lime build <target>`)
        HaxeEnvironmentStore environment = HaxeEnvironmentStore.getInstance(openedProject);
        if (environment.getCompileCommand(containerId) == null) {
          environment.setCompileCommand(containerId, new HaxeEnvironmentStore.CompileCommand(file.getPath(), null, ""));
        }
      }));
  }
}
