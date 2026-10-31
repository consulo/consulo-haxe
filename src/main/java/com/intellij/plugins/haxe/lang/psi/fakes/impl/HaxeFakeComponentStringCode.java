package com.intellij.plugins.haxe.lang.psi.fakes.impl;

import consulo.navigation.ItemPresentation;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeIdentifier;
import com.intellij.plugins.haxe.lang.psi.fakes.HaxeFakeComponentName;
import com.intellij.plugins.haxe.lang.psi.fakes.HaxeFakeNamedComponent;
import consulo.language.psi.PsiElement;
import icons.HaxeIcons;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import consulo.localize.LocalizeValue;
import consulo.ui.image.Image;

public class HaxeFakeComponentStringCode extends HaxeFakeNamedComponent {


    public static final String NAME = "code";
    private final HaxeFakeComponentName componentName;
    private final HaxeIdentifier parent;

    public HaxeFakeComponentStringCode(HaxeIdentifier parent) {
        this.componentName = new HaxeFakeComponentName(parent);
        this.parent = parent;
    }

    @Override
    public String getDocsText() {
        return """
               *Language feature*
               
               Obtains the character code of a single character.
               ```haxe
               "x".code // 120
               ```
               can be used to inline the character code at compile time.
               Note that this only works on String literals of length 1.
               """;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getQuickNavigateInfo() {
        return "code";
    }

    @Override
    public HaxeComponentType getComponentType() {
        return HaxeComponentType.FIELD;
    }


    @Override
    public @Nullable HaxeComponentName getComponentName() {
        return componentName;
    }

    @Override
    public PsiElement getParent() {
        return parent;
    }

    @Override
    public PsiElement getNavigationElement() {
        return parent;
    }

    @Override
    public @Nullable ItemPresentation getPresentation() {
        return new ItemPresentation() {

            @Override
            public LocalizeValue getPresentableText() {
                return LocalizeValue.ofNullable(parent.getText());
            }

            @Override
            public @Nullable Image getIcon() {
                return HaxeIcons.Field;
            }

            @Override
            public @Nullable String getLocationString() {
              return null;
            }
        };
    }
}
