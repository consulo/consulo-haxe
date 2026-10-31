package com.intellij.plugins.haxe.v2.buildtools.settings;

import consulo.component.persist.PersistentStateComponent;
import consulo.component.persist.State;
import consulo.component.persist.Storage;
import consulo.project.Project;
import consulo.util.lang.StringUtil;
import consulo.util.io.PathUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * Per-container (module / project root) "tests build files": the build files
 * that supply libs, defines, target and classpaths for the container's test
 * runs. A container may hold SEVERAL — one per sub-project or framework.
 * Shares {@code .idea/haxeBuildConfig.xml} with the other build-settings stores.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@State(name = "HaxeTestsBuildFiles", storages = @Storage("haxeBuildConfig.xml"))
public final class HaxeTestsBuildFileStore implements PersistentStateComponent<HaxeTestsBuildFileStore.State> {

  public static final class State {
    public List<ContainerTestsFile> testsFiles = new ArrayList<>();
    public List<ContainerTestsFile> excludedFiles = new ArrayList<>();
  }

  public static final class ContainerTestsFile {
    public String containerId;
    public String filePath;
  }

  private final @Nullable Project project;
  private State state = new State();

  @Inject
  public HaxeTestsBuildFileStore(Project project) {
    this.project = project;
  }

  /** State tests exercise load/get/set without a project; no events fire then. */
  public HaxeTestsBuildFileStore() {
    this.project = null;
  }

  public static HaxeTestsBuildFileStore getInstance(Project project) {
    return project.getService(HaxeTestsBuildFileStore.class);
  }

  @Override
  public State getState() {
    return state;
  }

  @Override
  public void loadState(State state) {
    if (state.testsFiles == null) {
      state.testsFiles = new ArrayList<>();
    }
    if (state.excludedFiles == null) {
      state.excludedFiles = new ArrayList<>();
    }
    this.state = state;
    HaxeBuildSettingsListener.Events.publisher(project).stateLoaded();
  }

  /** A marked or excluded tests build file keeps its mark when it, or a folder above it, is moved or renamed; whether anything changed. */
  public boolean moveFile(String oldPath, String newPath) {
    boolean changed = false;
    for (ContainerTestsFile entry : state.testsFiles) changed |= moveEntry(entry, oldPath, newPath);
    for (ContainerTestsFile entry : state.excludedFiles) changed |= moveEntry(entry, oldPath, newPath);
    return changed;
  }

  private static boolean moveEntry(ContainerTestsFile entry, String oldPath, String newPath) {
    if (entry.filePath == null) return false;
    String movedFile = HaxeStoredPaths.moved(entry.filePath, oldPath, newPath);
    boolean changed = !movedFile.equals(entry.filePath);
    entry.filePath = movedFile;
    return changed;
  }

  /** The container's marked tests build file paths (possibly none). */
  public List<String> getTestsFilePaths(String containerId) {
    return state.testsFiles.stream()
      .filter(entry -> containerId.equals(entry.containerId))
      .map(entry -> StringUtil.nullize(entry.filePath))
      .filter(Objects::nonNull)
      .toList();
  }

  /** Every marked tests build file across all containers - the gutter markers resolve a source file's owner from these. */
  public List<String> getAllTestsFilePaths() {
    return state.testsFiles.stream()
      .map(entry -> StringUtil.nullize(entry.filePath))
      .filter(Objects::nonNull)
      .distinct()
      .toList();
  }

  /** Marks a tests build file in the container (clearing any exclusion); already-marked files stay marked once. */
  public void markTestsFile(String containerId, String filePath) {
    boolean marked = state.testsFiles.stream().anyMatch(entryFor(containerId, filePath));
    if (!marked) {
      state.testsFiles.add(newEntry(containerId, filePath));
    }
    state.excludedFiles.removeIf(entryFor(containerId, filePath));
    notifyChanged(containerId);
  }

  /**
   * Takes the file out of the container's tests set: the mark is removed AND
   * an exclusion is recorded, so a conventionally-named file (test.hxml)
   * stays out instead of reappearing as a suggestion.
   */
  public void unmarkTestsFile(String containerId, String filePath) {
    state.testsFiles.removeIf(entryFor(containerId, filePath));
    boolean excluded = state.excludedFiles.stream().anyMatch(entryFor(containerId, filePath));
    if (!excluded) {
      state.excludedFiles.add(newEntry(containerId, filePath));
    }
    notifyChanged(containerId);
  }

  /** Every excluded path across all containers - the gutter markers skip these. */
  public List<String> getAllExcludedFilePaths() {
    return state.excludedFiles.stream()
      .map(entry -> StringUtil.nullize(entry.filePath))
      .filter(Objects::nonNull)
      .distinct()
      .toList();
  }

  /**
   * The container's tests build files among its known build files, each file
   * an independent toggle: explicitly MARKED files plus the CONVENTIONAL
   * candidates (test.hxml/tests.hxml names, files under a tests/ directory)
   * minus explicit EXCLUSIONS - what unmarking a conventional file records.
   * Candidate order is preserved.
   */
  public List<String> resolveTestsFiles(String containerId,
                                        @Nullable String containerRoot,
                                        List<String> candidatePaths) {
    List<String> marked = getTestsFilePaths(containerId);
    List<String> excluded = state.excludedFiles.stream()
      .filter(entry -> containerId.equals(entry.containerId))
      .map(entry -> entry.filePath)
      .toList();
    return candidatePaths.stream()
      .filter(candidate -> marked.contains(candidate)
                           || (isConventionalTestsPath(candidate, containerRoot) && !excluded.contains(candidate)))
      .toList();
  }

  /**
   * Whether the path is a tests build by CONVENTION - a test.hxml/tests.hxml
   * name, or any build file under a tests/ directory of its container.
   * {@code containerRoot} is the container's root directory: its own name
   * counts (a tests module), the directories above it do not (a checkout
   * under {@code D:/tests/app} is not all tests); null checks the whole path.
   */
  public static boolean isConventionalTestsPath(String path, @Nullable String containerRoot) {
    return isConventionalTestsFileName(path) || isUnderTestsDirectory(path, containerRoot);
  }

  private static boolean isConventionalTestsFileName(String path) {
    String name = PathUtil.getFileName(path).toLowerCase(Locale.ROOT);
    return name.equals("test.hxml") || name.equals("tests.hxml");
  }

  private static boolean isUnderTestsDirectory(String path, @Nullable String containerRoot) {
    String parents = normalized(PathUtil.getParentPath(path));
    String aboveRoot = containerRoot == null ? "" : normalized(PathUtil.getParentPath(containerRoot));
    if (!aboveRoot.isEmpty() && parents.startsWith(aboveRoot + "/")) {
      parents = parents.substring(aboveRoot.length() + 1);
    }
    for (String segment : StringUtil.tokenize(parents, "/")) {
      if (segment.equals("tests")) return true;
    }
    return false;
  }

  private static String normalized(String path) {
    return path.replace('\\', '/').toLowerCase(Locale.ROOT);
  }

  /** Matches the entry identified by the container/path pair. */
  private static Predicate<ContainerTestsFile> entryFor(String containerId, String filePath) {
    return entry -> containerId.equals(entry.containerId) && filePath.equals(entry.filePath);
  }

  private static ContainerTestsFile newEntry(String containerId, String filePath) {
    ContainerTestsFile entry = new ContainerTestsFile();
    entry.containerId = containerId;
    entry.filePath = filePath;
    return entry;
  }

  private void notifyChanged(String containerId) {
    HaxeBuildSettingsListener.Events.publisher(project).testsMarkChanged(containerId);
  }
}
