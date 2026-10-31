package com.intellij.plugins.haxe.model.evaluator;

import consulo.document.util.TextRange;
import consulo.virtualFileSystem.VirtualFile;
import consulo.language.psi.PsiElement;
import com.intellij.psi.search.scope.RangeBasedLocalSearchScope;

import java.util.ArrayList;
import java.util.List;

public class RangeLocalSearchScope extends RangeBasedLocalSearchScope {

    final PsiElement [] elements;
    final TextRange [] ranges;


    public RangeLocalSearchScope(PsiElement element, PsiElement parent) {
        super("", true);
        List<? super PsiElement> list = new ArrayList<>();
        int start = element.getTextRange().getEndOffset();
        int end = parent.getTextRange().getEndOffset();

        collectPsiElementsAtRange(element.getContainingFile(), list, start, end);

        this.elements = list.toArray(PsiElement.EMPTY_ARRAY);
        this.ranges = new TextRange[] {new TextRange(start,end)};
    }

    @Override
    public TextRange [] getRanges(VirtualFile file) {
        return ranges;
    }

    @Override
    protected PsiElement [] getPsiElements() {
         return elements;
    }
}
