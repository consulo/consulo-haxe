/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.ide.inspections;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.scheme.InspectionManager;
import consulo.language.ast.ASTNode;
import consulo.language.ast.FileASTNode;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.language.psi.PsiFile;
import consulo.language.impl.ast.LeafElement;
import consulo.language.impl.ast.TreeUtil;
import consulo.language.ast.IElementType;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import consulo.localize.LocalizeValue;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

/**
 * Created by ebishton on 2/19/15.
 */
@ExtensionImpl
public class HaxePreprocessorInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.name");
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspection.preprocessor.symbol.name");
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }

  @Override
  public String getShortName() {
    return "HaxePreprocessorInspection";
  }

  @Nullable
  @Override
  public ProblemDescriptor[] checkFile(PsiFile file, final InspectionManager manager, final boolean isOnTheFly) {
    if (!(file instanceof HaxeFile)) return null;
    final List<ProblemDescriptor> result = new ArrayList<ProblemDescriptor>();
    final ProblemReporter reporter = new ProblemReporter() {
      @Override
      public void reportProblem(ASTNode node, String message) {
        result.add( manager.createProblemDescriptor( node.getPsi(),
                                                     message,
                                                     (LocalQuickFix)null,
                                                     ProblemHighlightType.ERROR,
                                                     isOnTheFly));
      }
    };

    FileASTNode node1 = file.getNode();
    LeafElement firstLeaf = TreeUtil.findFirstLeaf(node1);

    Stack<List<ASTNode>> levels = new Stack<List<ASTNode>>();
    List<ASTNode> nodes = new ArrayList<ASTNode>();
    // Push the root node, just in case there is no #if to start it off.
    levels.push(nodes);

    ASTNode leaf = firstLeaf;
    while (leaf != null) {
      IElementType leafElementType = leaf.getElementType();

      if (leafElementType.equals(HaxeTokenTypes.PPIF)) {
        nodes = new ArrayList<ASTNode>();
        levels.push(nodes);
        nodes.add(leaf);
      }
      else if (leafElementType.equals(HaxeTokenTypes.PPEND)) {
        nodes.add(leaf);
        // Leave the base level in place, even if there are extra ends.
        if (levels.size() > 1) {
          validateLevel(nodes, reporter);
          levels.pop();
          nodes = levels.peek();
        }
      }
      else if (leafElementType.equals(HaxeTokenTypes.PPELSEIF)) {
        nodes.add(leaf);
      }
      else if (leafElementType.equals(HaxeTokenTypes.PPELSE)) {
        nodes.add(leaf);
      }
      leaf = TreeUtil.nextLeaf(leaf);
    }

    // Any levels that are still left need to be validated.
    for (List<ASTNode> level : levels) {
      validateLevel(level, reporter);
    }

    return ArrayUtil.toObjectArray(result, ProblemDescriptor.class);
  }

  private void validateLevel(List<ASTNode> nodes, ProblemReporter reporter) {

    if (nodes.isEmpty()) {
      return;
    }

    // #if better be first.  #end better be last.
    ASTNode node = nodes.get(0);
    if (node.getElementType() != HaxeTokenTypes.PPIF) {
      markAllNodes(nodes, "Missing #\bif for this conditional compiler directive.", reporter);
    }
    node = nodes.get(nodes.size()-1);
    if (node.getElementType() != HaxeTokenTypes.PPEND) {
      markAllNodes(nodes, "Missing #\bend for this conditional compiler directive.", reporter);
    }

    node = null;
    boolean sawElse = false;
    boolean sawEnd = false;
    for (ASTNode current : nodes) {
      if (current.getElementType() == HaxeTokenTypes.PPELSEIF) {
        if (sawElse) {
          reporter.reportProblem(current, "#\belseif follows #\belse.  This conditional section cannot be reached.");
        }
        // Could also detect multiple elseif blocks with the same or similar conditions.
      } else if (current.getElementType() == HaxeTokenTypes.PPELSE) {
        if (sawElse) {
          reporter.reportProblem(current, "Multiple #\belse sections for this compiler conditional.  This section cannot be reached.");
        }
        sawElse = true;
      } else if (current.getElementType() == HaxeTokenTypes.PPEND) {
        if (sawEnd) {
          reporter.reportProblem(current, "Duplicate #\bend. Missing #\bif for this conditional compiler directive?");
        }
        sawEnd = true;
      }
      node = current;
    }
  }

  private void markAllNodes(List<ASTNode> nodes, String message, ProblemReporter reporter) {
    for (ASTNode node : nodes) {
      reporter.reportProblem(node, message);
    }
  }


  private abstract static class ProblemReporter {
    public abstract void reportProblem(ASTNode node, String message);
  }

}
