package com.intellij.plugins.haxe.v2.buildtools.info;

import com.intellij.plugins.haxe.haxelib.HaxelibRepositoryLayout;
import com.intellij.plugins.haxe.util.HaxeExternalPaths;
import com.intellij.plugins.haxe.v2.buildtools.HaxeProjectTrust;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.buildtools.NmeProjects;
import consulo.process.cmd.GeneralCommandLine;
import consulo.process.local.CapturingProcessHandler;
import consulo.process.local.ProcessOutput;
import consulo.disposer.Disposable;
import consulo.project.Project;
import consulo.util.io.FileUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeLibDependency;
import com.intellij.plugins.haxe.v2.buildsystem.HxmlFileParser;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeProjectInfoCache.Key;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeProjectInfoCache.Outcome;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFile;
import com.intellij.plugins.haxe.v2.buildtools.HaxeBuildEventListener;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.intellij.plugins.haxe.v2.buildtools.info.HaxeProjectInfoCache.firstErrorLine;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;
import consulo.process.internal.CapturingProcessHandler;
import consulo.process.util.ProcessOutput;

/**
 * Resolves the effective compiler configuration of NME project files (nmml).
 * The nme tool has no side-effect-free display command, but its {@code prepare}
 * command runs the full project evaluation (conditionals, include.nmml
 * transitives, asset handlers) and generates the build hxml without compiling;
 * {@code -bin} redirects everything into a temp directory so the project tree
 * stays untouched. The generated hxml flattens haxelibs into classpaths and
 * carries no -lib lines, so library identities are recovered from the
 * classpaths that point into the haxelib repository.
 *
 * Results are cached per (file, target, toolchain) and refreshed in the
 * background via {@link HaxeProjectInfoCache} - callers get the cached value
 * (possibly stale, possibly null on first ask) immediately and a callback once
 * a refresh lands. A failed run retries a bounded number of times per file
 * revision, so a broken toolchain never causes refresh loops.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@CustomLog
public final class HaxeNmeProjectInfoService implements Disposable {

  private static final int PREPARE_TIMEOUT_MS = 60_000;
  private static final String BUILD_FILE_MARKER = "PREPARE BUILD_FILE=";
  private static final String PREPARE_TOOL = "nme prepare";

  /**
   * One landed evaluation: the parsed info for the tool window plus the
   * generated build hxml's content — the display service builds the
   * compilation-server context from it. The hxml references the RETAINED
   * prepared directory (generated ApplicationMain, boot classpath, asset
   * resources), which lives until the evaluation is replaced or invalidated.
   */
  public record Evaluation(HaxeBuildFileInfo info, String hxmlContent) {
  }

  private record PreparedRun(Evaluation evaluation, Path preparedDir) {
  }

  private final Project project;
  private final HaxeProjectInfoCache<PreparedRun> cache;
  private final HaxeBuildToolFailures failures;

  @Inject
  public HaxeNmeProjectInfoService(Project project) {
    this.project = project;
    this.failures = HaxeBuildToolFailures.getInstance(project);
    this.cache = new HaxeProjectInfoCache<>(project, "Haxe nme prepare", HaxeNmeProjectInfoService::deletePreparedDir);
  }

  public static HaxeNmeProjectInfoService getInstance(Project project) {
    return project.getService(HaxeNmeProjectInfoService.class);
  }

  /**
   * The file's evaluation for the target, or null when not resolved (yet).
   * Schedules a background run when the cache is stale; the landing is
   * announced as {@link HaxeBuildEventListener#evaluationLanded}. Safe to call
   * from read actions.
   */
  @Nullable
  public Evaluation getCachedOrSchedule(HaxeBuildFile buildFile,
                                        String targetFlag,
                                        @Nullable String preferredSdkName) {
    return getCachedOrSchedule(buildFile, targetFlag, preferredSdkName, HaxeProjectInfoCache.NO_CALLBACK);
  }

  /**
   * {@link #getCachedOrSchedule(HaxeBuildFile, String, String)} for a caller
   * that must react to the evaluation this call starts: {@code onUpdated}
   * runs on the EDT when it lands. Kept by identity, so pass one long-lived
   * instance.
   */
  @Nullable
  public Evaluation getCachedOrSchedule(HaxeBuildFile buildFile,
                                        String targetFlag,
                                        @Nullable String preferredSdkName,
                                        Runnable onUpdated) {
    // prepare runs the nme tool from the project's local .haxelib and
    // evaluates the project build description - project code
    if (!HaxeProjectTrust.checkForBackgroundEvaluation(project)) {
      return null;
    }
    String haxelibPath = HaxeToolPathResolver.resolveHaxelibExecutable(project, preferredSdkName);
    Key key = new Key(buildFile.file().getPath(), targetFlag, haxelibPath);
    long stamp = buildFile.file().getModificationStamp();

    // captured here - the executor thread must not touch the VirtualFile
    VirtualFile parent = buildFile.file().getParent();
    String workDirectory = parent != null ? parent.getPath() : project.getBasePath();
    String fileName = buildFile.file().getName();
    PreparedRun run = cache.getCachedOrSchedule(key, stamp, () -> evaluate(key, fileName, workDirectory), onUpdated);
    return run != null ? run.evaluation() : null;
  }

  /**
   * The nmml's info as the build sees it for the selected target: target and
   * artifact derive statically from the selection (the tool's output layout
   * is fixed), while defines, classpaths and the FULL library set
   * (include.nmml transitives, asset handlers) come from the background
   * prepare evaluation. Until it lands — or without one: untrusted project,
   * failed tool — the raw xml parse serves with the selected target, its
   * conditions unevaluated. The prepared hxml flattens libs into classpaths,
   * so a run whose derived library list is empty keeps the declared one.
   * {@code onUpdated} is as in
   * {@link #getCachedOrSchedule(HaxeBuildFile, String, String, Runnable)}.
   * Call in a read action.
   */
  public HaxeBuildFileInfo effectiveInfo(HaxeBuildFile buildFile,
                                         HaxeBuildFileInfo raw,
                                         @Nullable String preferredSdkName,
                                         Runnable onUpdated) {
    VirtualFile file = buildFile.file();
    HaxeBuildFileInfo withArtifact = NmeProjects.withTargetArtifact(project, file, raw);

    String targetFlag = NmeProjects.selectedTargetFlag(project, file);
    Evaluation evaluation = getCachedOrSchedule(buildFile, targetFlag, preferredSdkName, onUpdated);
    if (evaluation == null) {
      return withArtifact;
    }
    HaxeBuildFileInfo prepared = evaluation.info();
    List<HaxeLibDependency> libraries = !prepared.libraries().isEmpty() ? prepared.libraries() : raw.libraries();
    return prepared.withTarget(withArtifact.target(), withArtifact.targetOutput()).withLibraries(libraries);
  }

  public void clearCache() {
    cache.clear();
  }

  /** Blocks until the preparations queued so far have run; their tool runs in the project file's folder. */
  public void awaitPreparationsForTests() throws Exception {
    cache.awaitQueuedEvaluations(PREPARE_TIMEOUT_MS);
  }

  /** Drops every cached evaluation of one build file (all targets/toolchains), forcing a re-run on the next ask. */
  public void invalidate(String filePath) {
    cache.invalidate(filePath);
  }

  private Outcome<PreparedRun> evaluate(Key key, String fileName, @Nullable String workDirectory) {
    PreparedRun run = runPrepare(key, fileName, workDirectory);
    return new Outcome<>(run, run != null);
  }

  /**
   * Runs one prepare into a fresh temp directory. On success the directory is
   * RETAINED (the returned evaluation's hxml references its generated sources
   * and resources — the compilation server reads them per request) and only
   * released when the cache entry is replaced or invalidated; a failed run
   * cleans up immediately.
   */
  @Nullable
  private PreparedRun runPrepare(Key key,
                                 String fileName,
                                 @Nullable String workDirectory) {
    Path tempBin = null;
    PreparedRun run = null;
    try {
      tempBin = Files.createTempDirectory("haxe-nme-prepare");
      List<String> command = List.of(key.haxelibPath(), "run", "nme", "prepare",
                                     fileName, key.targetFlag(), "-bin", tempBin.toString());
      GeneralCommandLine commandLine = new GeneralCommandLine(command).withWorkDirectory(workDirectory);
      ProcessOutput output = new CapturingProcessHandler(commandLine).runProcess(PREPARE_TIMEOUT_MS);
      if (output.isTimeout() || output.getExitCode() != 0) {
        log.warn("nme prepare failed for " + fileName + " (" + key.targetFlag() + "): " + firstErrorLine(output));
        failures.record(key.filePath(), HaxeBuildToolFailures.failureOf(PREPARE_TOOL, output));
        return null;
      }
      Evaluation evaluation = parsePreparedBuildFile(output.getStdout(), workDirectory, fileName);
      if (evaluation != null) {
        run = new PreparedRun(evaluation, tempBin);
      }
      failures.record(key.filePath(), null);
      return run;
    }
    catch (Exception e) {
      log.warn("nme prepare could not run for " + fileName + ": " + e.getMessage());
      failures.record(key.filePath(), HaxeBuildToolFailures.failureOf(PREPARE_TOOL, e));
      return null;
    }
    finally {
      if (tempBin != null && run == null) {
        FileUtil.delete(tempBin.toFile());
      }
    }
  }

  @Nullable
  private static Evaluation parsePreparedBuildFile(String stdout,
                                                   @Nullable String workDirectory,
                                                   String fileName) throws Exception {
    String buildFilePath = stdout.lines()
      .filter(line -> line.startsWith(BUILD_FILE_MARKER))
      .map(line -> line.substring(BUILD_FILE_MARKER.length()).trim())
      .findFirst()
      .orElse(null);
    if (buildFilePath == null) {
      log.warn("nme prepare printed no build file marker for " + fileName);
      return null;
    }

    Path hxml = HaxeExternalPaths.pathOf(buildFilePath);
    if (hxml == null) {
      log.warn("nme prepare named an unusable build file for " + fileName + ": " + buildFilePath);
      return null;
    }
    if (!hxml.isAbsolute() && workDirectory != null) {
      hxml = Path.of(workDirectory).resolve(hxml);
    }
    String content = Files.readString(hxml);
    HaxeBuildFileInfo parsed = HxmlFileParser.parse(content);
    List<HaxeLibDependency> libraries = withDerivedLibraries(parsed.libraries(), parsed.classpaths());
    return new Evaluation(parsed.withLibraries(libraries), content);
  }

  private static void deletePreparedDir(PreparedRun run) {
    FileUtil.delete(run.preparedDir().toFile());
  }

  /** The hxml's explicit -lib entries plus the identities its haxelib-repo classpaths encode. */
  private static List<HaxeLibDependency> withDerivedLibraries(List<HaxeLibDependency> declared,
                                                              List<String> classpaths) {
    Map<String, HaxeLibDependency> byName = new LinkedHashMap<>();
    for (HaxeLibDependency library : declared) {
      byName.putIfAbsent(library.name(), library);
    }
    for (String classpath : classpaths) {
      HaxeLibDependency library = libraryOfRepoClasspath(classpath);
      if (library != null) {
        byName.putIfAbsent(library.name(), library);
      }
    }
    return List.copyOf(byName.values());
  }

  @Nullable
  private static HaxeLibDependency libraryOfRepoClasspath(String classpath) {
    // either path separator
    String[] segments = classpath.split("[/\\\\]");
    for (int i = 1; i < segments.length; i++) {
      // <repo>/<name>/<version folder>/...: an scm checkout pins no version
      String version = HaxelibRepositoryLayout.versionOf(segments[i]);
      if (version != null) {
        boolean checkout = HaxelibRepositoryLayout.isScmDirName(segments[i]);
        return new HaxeLibDependency(segments[i - 1], checkout ? null : version);
      }
    }
    return null;
  }

  @Override
  public void dispose() {
    cache.shutdown();
  }
}
