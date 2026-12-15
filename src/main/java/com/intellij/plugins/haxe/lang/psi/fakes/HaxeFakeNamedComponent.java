package com.intellij.plugins.haxe.lang.psi.fakes;

import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.metadata.HaxeMetadataList;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTypeName;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.meta.PsiMetaData;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

import javax.swing.*;

public abstract class HaxeFakeNamedComponent  extends HaxeFakePsiElement implements HaxeNamedComponent {

    private static final HaxeMetadataList EMPTY_META = new HaxeMetadataList();

    @Override
    public @Nullable HaxeNamedComponent getTypeComponent() {
        return null;
    }

    @Override
    public boolean isPublic() {
        return false;
    }

    @Override
    public boolean isStatic() {
        return false;
    }

    @Override
    public boolean isOverride() {
        return false;
    }

    @Override
    public boolean isOverload() {
        return false;
    }

    @Override
    public boolean isInline() {
        return false;
    }

    @Override
    public boolean isDynamic() {
        return false;
    }

    @Override
    public String filterName() {
        return "";
    }

    @Override
    public PsiElement getModiferPsi(IElementType tokenType) {
        return null;
    }

    @Override
    public abstract HaxeComponentType getComponentType();

    @Override
    public IElementType getTokenType() {
        return null;
    }

    @Override
    public String getDocsText() {
        return "";
    }

    @Override
    public HaxeNamedComponent getDocsPsi() {
        return null;
    }

    @Override
    public abstract String getName();


    @Override
    public HaxeMetadataList getMetadataList(@Nullable Class<? extends HaxeMeta> metadataType) {
        return EMPTY_META;
    }

    @Override
    public boolean hasMetadata(HaxeMetadataTypeName name, @Nullable Class<? extends HaxeMeta> metadataType) {
        return false;
    }

    @Nullable
    public HaxeMethodModel getModel() {
        return null;
    }

    public abstract String getQuickNavigateInfo();
}
