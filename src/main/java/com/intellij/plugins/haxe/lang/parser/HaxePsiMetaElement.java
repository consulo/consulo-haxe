package com.intellij.plugins.haxe.lang.parser;

import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import consulo.language.psi.PsiElement;
import consulo.language.impl.psi.LazyParseablePsiElement;
import consulo.language.ast.IElementType;
import consulo.application.util.CachedValuesManager;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;
import consulo.language.psi.util.LanguageCachedValueUtil;

public class HaxePsiMetaElement extends LazyParseablePsiElement implements HaxeLazyWithOwner {

    public HaxePsiMetaElement(IElementType type, @Nullable CharSequence buffer) {
        super(type, buffer);
    }


    public @Nullable HaxeNamedComponent getOwner() {
        return LanguageCachedValueUtil.getProjectPsiDependentCache(this, HaxePsiMetaElement::_getOwner);
    }

    private static @Nullable HaxeNamedComponent _getOwner(PsiElement element) {
        HaxeNamedComponent namedComponent = PsiTreeUtil.getNextSiblingOfType(element, HaxeNamedComponent.class);
        if(namedComponent != null) return namedComponent;
        // if not member of a class, try to see if its a module member (can be  more than just class, ex. field, method)
        HaxeModule module = PsiTreeUtil.getNextSiblingOfType(element, HaxeModule.class);
        if(module != null) {
            PsiElement firstChild = module.getFirstChild();
            if(firstChild instanceof HaxeNamedComponent namedComponent2 ) return namedComponent2;
            return PsiTreeUtil.getNextSiblingOfType(firstChild, HaxeNamedComponent.class);
        }
        return null;
    }

}
