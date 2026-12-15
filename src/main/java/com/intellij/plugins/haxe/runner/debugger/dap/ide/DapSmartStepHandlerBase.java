package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.document.util.TextRange;
import consulo.execution.debug.XSourcePosition;
import consulo.execution.debug.frame.XSuspendContext;
import consulo.execution.debug.step.XSmartStepIntoHandler;
import consulo.execution.debug.step.XSmartStepIntoVariant;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.image.Image;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * What both smart-step flavours ({@link AdapterTargetsSmartStepHandler},
 * {@link PsiResolvedSmartStepHandler}) share: the async entry point the
 * platform drives (the variants are computed on the DAP request thread, never
 * on the EDT), the plain Step Into (F7) showing the same chooser, one popup
 * title, and the variants' presentation (the method icon and the highlight of
 * the call's name on the stopped line). A flavour computes its variants and
 * performs the chosen step.
 */
abstract class DapSmartStepHandlerBase<V extends DapSmartStepHandlerBase.Variant> implements XSmartStepIntoHandler<V> {
  protected final HaxeDapDebugProcess process;

  protected DapSmartStepHandlerBase(HaxeDapDebugProcess process) {
    this.process = process;
  }

  // Consulo: computed on a pooled thread (upstream: its DAP request thread), never on the EDT
  @Override
  public CompletableFuture<List<V>> computeSmartStepVariantsAsync(XSourcePosition position) {
    return CompletableFuture.supplyAsync(() -> computeSmartStepVariants(position), AppExecutorUtil.getAppExecutorService());
  }

  // The PLAIN Step Into action (F7) consults this - the default returns a
  // failed future, meaning "no variants, just step". Returning the variants
  // makes F7 behave like the Java debugger: with more than one call on the
  // line the same highlight/Tab chooser appears; with zero or one the
  // platform performs an ordinary step into.
  @Override
  public CompletableFuture<List<V>> computeStepIntoVariants(XSourcePosition position) {
    return computeSmartStepVariantsAsync(position);
  }

  @Override
  public String getPopupTitle(XSourcePosition position) {
    return HaxeDebuggerBundle.message("dap.debugger.smart.step.into.title");
  }

  @Override
  public void startStepInto(V variant, @Nullable XSuspendContext context) {
    startStepInto(variant);
  }

  protected abstract void startStepInto(V variant);

  /** A call on the stopped line the user may enter, with the range of its name for the editor highlight (null: not found in the PSI). */
  abstract static class Variant extends XSmartStepIntoVariant {
    private final @Nullable TextRange highlightRange;

    Variant(@Nullable TextRange highlightRange) {
      this.highlightRange = highlightRange;
    }

    @Override
    public Image getIcon() {
      return PlatformIconGroup.nodesMethod();
    }

    @Override
    public @Nullable TextRange getHighlightRange() {
      return highlightRange;
    }
  }
}
