package com.intellij.plugins.haxe.profiler.bridge.data;

import consulo.disposer.Disposable;
import consulo.execution.profiler.ProfilerMetricTree;
import consulo.execution.profiler.NewCallTreeOnlyProfilerData;
import consulo.execution.profiler.ProfilerData;
import consulo.project.Project;
import com.intellij.plugins.haxe.profiler.bridge.HaxeLiveCaptures;
import org.jspecify.annotations.Nullable;

import javax.swing.JComponent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Haxe profiling data for the profiler views: the standard call-tree
 * tabs plus the Call Chart.
 * <p>
 * Consulo: the platform shows {@link NewCallTreeOnlyProfilerData} (call trees
 * with their value metrics) and lets a {@code ProfilerDataViewProvider} add
 * tabs to it. {@link #toProfilerData()} hands the platform the call trees with
 * a renderer carrying this object, and {@code HaxeCallChartViewProvider} adds
 * the Call Chart tab for it.
 */
// TODO Consulo platform: upstream's LIVE view (tree tabs from the partial file, the chart
// refreshing while the capture is written, one rebuild on completion) needs a profiler session
// that swaps its result in place; the platform's session appends a new result per DataReady,
// so a capture opens once it is complete (HaxeLiveCaptures stays for the chart's live mode)
public abstract class HaxeChartedProfilerData {

  private final List<ProfilerMetricTree> trees;

  /** {@code trees}: the call trees per metric, the first one shown initially. */
  protected HaxeChartedProfilerData(List<ProfilerMetricTree> trees) {
    this.trees = List.copyOf(trees);
  }

  /** The charted data a profiler data object carries; null for data from elsewhere. */
  @Nullable
  public static HaxeChartedProfilerData of(ProfilerData data) {
    return data instanceof NewCallTreeOnlyProfilerData callTree
           && callTree.getRenderer() instanceof HaxeCallStackElementRenderer renderer
           ? renderer.charted()
           : null;
  }

  /** The data the platform's profiler views show. */
  public final ProfilerData toProfilerData() {
    return new NewCallTreeOnlyProfilerData(trees, new HaxeCallStackElementRenderer(this));
  }

  /** The session file a live capture may still be writing; null for data from elsewhere. */
  @Nullable
  protected abstract Path sessionFile();

  /** Whether a finished capture has anything for the Call Chart to show. */
  public abstract boolean hasChartData();

  /** The Call Chart: self-refreshing while {@code live} is non-null. */
  protected abstract JComponent createCallChart(Project project, HaxeLiveCaptures.@Nullable Entry live,
                                                Disposable parent);

  /** The data parsed again from the completed session file. */
  protected abstract HaxeChartedProfilerData reparse(Path completedFile) throws IOException;

  /** The Call Chart tab's component; a capture still being written gets the self-refreshing chart. */
  public final JComponent createCallChart(Project project, Disposable parent) {
    Path file = sessionFile();
    HaxeLiveCaptures.Entry live = file == null ? null : HaxeLiveCaptures.find(file);
    return createCallChart(project, live != null && live.isLive() ? live : null, parent);
  }
}
