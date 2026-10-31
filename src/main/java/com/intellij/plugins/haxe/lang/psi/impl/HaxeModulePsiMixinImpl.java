package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import consulo.navigation.ItemPresentation;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeModuleStub;
import com.intellij.plugins.haxe.model.HaxeModelTarget;
import com.intellij.plugins.haxe.model.HaxeModuleModel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiNamedElement;
import consulo.language.ast.IElementType;
import consulo.language.util.IncorrectOperationException;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.localize.LocalizeValue;
import consulo.ui.image.Image;

public abstract class HaxeModulePsiMixinImpl extends HaxeStubBasedPsiElementBase<HaxeModuleStub> implements HaxeModelTarget, HaxeModule, PsiNamedElement {

    private HaxeModuleModel model;

    public HaxeModulePsiMixinImpl(ASTNode node) {
        super(node);
    }

    public HaxeModulePsiMixinImpl(HaxeModuleStub stub, IElementType nodeType) {
        super(stub, nodeType);
    }

    @Override
    public HaxeModuleModel getModel() {
        if (model == null || !model.isValid()) {
            model = new HaxeModuleModel(this);
        }
        return model;
    }

    @Override
    public String getName() {
        return getModel().getName();
    }

    @Override
    public PsiElement setName(String name) throws IncorrectOperationException {
        return this; // Ignoring as this element is inheriting its name from the file name
    }

    @Override
    public ItemPresentation getPresentation() {
        return new ItemPresentation() {
            @Override
            public LocalizeValue getPresentableText() {
                return LocalizeValue.ofNullable(getModel().getName());
            }

            @Override
            public @Nullable Image getIcon() {
                return HaxeIcons.Module;
            }

            @Override
            public @Nullable String getLocationString() {
                return getModel().getPackageName();
            }
        };
    }
}
