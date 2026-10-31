package com.intellij.plugins.haxe.spellchecker.grazie;

import com.intellij.grazie.text.ProblemFilter;
import com.intellij.grazie.text.TextProblem;

public class HaxeGrazieProblemFilter  extends ProblemFilter {
    @Override
    public boolean shouldIgnore(TextProblem problem) {
        return false;
    }
}
