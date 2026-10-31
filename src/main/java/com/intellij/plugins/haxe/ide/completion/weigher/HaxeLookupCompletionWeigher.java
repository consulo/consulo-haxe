package com.intellij.plugins.haxe.ide.completion.weigher;

import consulo.language.editor.completion.CompletionLocation;
import consulo.language.editor.completion.CompletionWeigher;
import consulo.language.editor.completion.lookup.LookupElement;
import com.intellij.plugins.haxe.ide.completion.HaxeCompletionPriorityUtil;
import com.intellij.plugins.haxe.ide.lookup.HaxeLookupElement;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeLookupCompletionWeigher extends CompletionWeigher {
  @Override
  public Comparable<HaxeLookupElement> weigh(LookupElement element, CompletionLocation location) {
    if (element instanceof HaxeLookupElement haxeLookupElement) {
      HaxeCompletionPriorityUtil.calculatePriority(haxeLookupElement, location);
      return haxeLookupElement;
    }
    return null;
  }
}
