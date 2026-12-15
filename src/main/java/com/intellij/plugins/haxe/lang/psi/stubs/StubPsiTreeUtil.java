package com.intellij.plugins.haxe.lang.psi.stubs;

import consulo.language.psi.PsiElement;
import consulo.language.psi.StubBasedPsiElement;
import consulo.language.psi.stub.StubElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.SmartList;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;

import static consulo.language.psi.util.PsiTreeUtil.findChildrenOfAnyType;

public class StubPsiTreeUtil {

    public static <T extends PsiElement> T getStubOrPsiParentOfType(PsiElement element, Class<? extends T>... classes) {
        PsiElement parent = element.getParent();
        while (parent != null) {
            for (Class<? extends T> aClass : classes) {
                if (aClass.isInstance(parent)) return (T)parent;
            }
            if (parent instanceof StubBasedPsiElement<?> stubBase) {
                StubElement<?> stub = stubBase.getStub();
                if (stub != null) {
                    StubElement<?> parentStub = stub.getParentStub();
                    parent = parentStub.getPsi();
                    continue;
                }
            }
            parent = parent.getParent();
        }
        return null;
    }
    public static <T extends PsiElement> T getStubOrPsiParentOfType(PsiElement element, Class<? extends T> cls, boolean strict) {
        PsiElement parent =  strict ? element.getParent() : element;
        while (parent != null) {
            if (cls.isInstance(parent)) return (T)parent;
            if (parent instanceof StubBasedPsiElement<?> stubBase) {
                StubElement<?> stub = stubBase.getStub();
                if (stub != null) {
                    return stub.getParentStubOfType(cls);
                }
            }
            parent = parent.getParent();
        }
        return null;
    }

    // Consulo: PsiTreeUtil#getChildrenOfAnyType is not available
    @SafeVarargs
    private static <T extends PsiElement> List<T> childrenOfAnyType(PsiElement element, Class<? extends T>... classes) {
        List<T> result = new SmartList<>();
        for (PsiElement child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (PsiTreeUtil.instanceOf(child, classes)) {
                @SuppressWarnings("unchecked") T t = (T)child;
                result.add(t);
            }
        }
        return result;
    }

    public static <T extends PsiElement> List<T> getStubChildrenOfAnyType(@Nullable PsiElement element, Class<? extends T> ... classes) {
        if (element == null) return Collections.emptyList();

        StubElement<?> stub = element instanceof StubBasedPsiElement ? ((StubBasedPsiElement<?>)element).getStub() : null;
        if (stub == null) return childrenOfAnyType(element, classes);

        List<T> result = new SmartList<>();
        for (StubElement<?> childStub : stub.getChildrenStubs()) {
            PsiElement child = childStub.getPsi();
            if (PsiTreeUtil.instanceOf(child, classes)) {
                result.add((T)child);
            }
        }
        return result;
    }

}
