package com.intellij.plugins.haxe.lang.psi.fakes;

import consulo.navigation.ItemPresentation;
import com.intellij.plugins.haxe.lang.psi.HaxeIdentifier;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeComponentNameImpl;
import org.jspecify.annotations.Nullable;

import javax.swing.*;

public class HaxeFakeComponentName extends HaxeComponentNameImpl {
    private final HaxeIdentifier identifier;

    public HaxeFakeComponentName(HaxeIdentifier identifier) {
        super(identifier.getNode());
        this.identifier = identifier;
    }

    @Override
    public HaxeIdentifier getIdentifier() {
        return identifier;
    }

    @Override
    public boolean isSynthetic() {
        return true;
    }

    @Override
    public @Nullable ItemPresentation getPresentation() {
        return new ItemPresentation() {

            @Override
            public @Nullable String getPresentableText() {
                return identifier.getText();
            }

            @Override
            public @Nullable Icon getIcon(boolean unused) {
                return null;
            }
        };
    }
}
