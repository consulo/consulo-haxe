package com.intellij.plugins.haxe.ide.lookup;

import consulo.language.editor.completion.lookup.PrioritizedLookupElement;
import consulo.language.editor.completion.lookup.LookupElement;
import org.jspecify.annotations.NonNull;

public interface HaxeLookupElement extends Comparable<HaxeLookupElement> {
  HaxeCompletionPriorityData getPriority();

  @Override
  default int compareTo(@NonNull HaxeLookupElement other) {
    double otherValue = other.getPriority().calculate();
    double thisValue = this.getPriority().calculate();
    return Double.compare(thisValue, otherValue);
  }
}
