package com.intellij.plugins.haxe.model.evaluator;

import consulo.document.util.TextRange;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.scope.LocalSearchScope;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.ArrayList;
import java.util.List;

// Consulo: there is no RangeBasedLocalSearchScope; the elements in the range are collected up front
// and handed to LocalSearchScope directly.
public class RangeLocalSearchScope extends LocalSearchScope {

    final PsiElement [] elements;
    final TextRange [] ranges;


    public RangeLocalSearchScope(PsiElement element, PsiElement parent) {
        this(collectElements(element, parent), new TextRange(element.getTextRange().getEndOffset(), parent.getTextRange().getEndOffset()));
    }

    private RangeLocalSearchScope(PsiElement [] elements, TextRange range) {
        super(elements, "", true);
        this.elements = elements;
        this.ranges = new TextRange[] {range};
    }

    private static PsiElement [] collectElements(PsiElement element, PsiElement parent) {
        List<? super PsiElement> list = new ArrayList<>();
        int start = element.getTextRange().getEndOffset();
        int end = parent.getTextRange().getEndOffset();

        collectPsiElementsAtRange(element.getContainingFile(), list, start, end);

        return list.toArray(PsiElement.EMPTY_ARRAY);
    }

    // Consulo: ported from IntelliJ's RangeBasedLocalSearchScope
    private static void collectPsiElementsAtRange(PsiFile psiFile, List<? super PsiElement> elements, int start, int end) {
        int modifiedEnd = end;
        if (end == psiFile.getTextLength()) {
            modifiedEnd--;
        }

        PsiElement startElement = psiFile.findElementAt(start);
        PsiElement endElement = psiFile.findElementAt(modifiedEnd);
        if (startElement == null || endElement == null) {
            return;
        }

        final PsiElement commonParent = PsiTreeUtil.findCommonParent(startElement, endElement);
        if (commonParent == null) {
            return;
        }

        final PsiElement[] children = commonParent.getChildren();
        TextRange range = new TextRange(start, end);
        if (children.length == 0) {
            if (commonParent.getContainingFile() != null && range.intersects(commonParent.getTextRange())) {
                elements.add(commonParent);
            }
        }
        else {
            for (PsiElement child : children) {
                TextRange childRange = child.getTextRange();
                if (!(child instanceof PsiWhiteSpace) &&
                    child.getContainingFile() != null &&
                    childRange != null &&
                    range.intersects(childRange)) {
                    elements.add(child);
                }
            }
        }
    }

    public TextRange [] getRanges(VirtualFile file) {
        return ranges;
    }

    protected PsiElement [] getPsiElements() {
         return elements;
    }
}
