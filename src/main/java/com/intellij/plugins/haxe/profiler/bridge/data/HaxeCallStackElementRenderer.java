package com.intellij.plugins.haxe.profiler.bridge.data;

import consulo.execution.profiler.BaseCallStackElement;
import consulo.execution.profiler.ui.BaseCallStackElementRenderer;
import consulo.ui.TextItemPresentation;
import consulo.ui.TextAttribute;
import org.jspecify.annotations.Nullable;

/**
 * The base renderer's defaults: text from {@code fullName()}, standard colors.
 * <p>
 * Consulo: the platform's call-tree data is final and carries only its trees
 * and a renderer, so the renderer also carries the charted data a Haxe
 * capture adds on top of the call tree ({@link HaxeChartedProfilerData#of}).
 */
public final class HaxeCallStackElementRenderer implements BaseCallStackElementRenderer {

  private final @Nullable HaxeChartedProfilerData charted;

  public HaxeCallStackElementRenderer() {
    this(null);
  }

  HaxeCallStackElementRenderer(@Nullable HaxeChartedProfilerData charted) {
    this.charted = charted;
  }

  @Nullable
  HaxeChartedProfilerData charted() {
    return charted;
  }

  @Override
  public void render(BaseCallStackElement element, TextItemPresentation presentation) {
    presentation.append(element.fullName(), TextAttribute.REGULAR);
  }
}
