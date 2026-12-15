package com.intellij.plugins.haxe.shader;

import com.intellij.plugins.haxe.lang.psi.HaxeCompiletimeMetaArg;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeStringLiteralImpl;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataCompileTimeMeta;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataType;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.inject.InjectedLanguagePlaces;
import consulo.language.inject.LanguageInjector;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.shader.glsl.GlslLanguage;

/**
 * Injects GLSL into the OpenFL shader metadata strings ({@code @:glFragmentBody("...")} and friends).
 */
@ExtensionImpl
public class OpenFLShaderLanguageInjector implements LanguageInjector {
    @Override
    public void injectLanguages(PsiLanguageInjectionHost host, InjectedLanguagePlaces injectionPlacesRegistrar) {
        if (!(host instanceof HaxeStringLiteralImpl literal) || !(literal.getParent() instanceof HaxeCompiletimeMetaArg compiletime)) {
            return;
        }
        HaxeMetadataCompileTimeMeta meta = PsiTreeUtil.getParentOfType(compiletime, HaxeMetadataCompileTimeMeta.class);
        if (meta == null) {
            return;
        }
        HaxeMetadataType metaType = meta.getType();
        if (metaType == null) {
            return;
        }
        TextRange range = new TextRange(1, literal.getTextLength() - 1);
        switch (metaType.getText()) {
            case "glFragmentBody", "glVertexBody" ->
                injectionPlacesRegistrar.addPlace(GlslLanguage.INSTANCE, range, "void main() {", "}");
            case "glFragmentHeader", "glVertexHeader", "glFragmentSource", "glVertexSource" ->
                injectionPlacesRegistrar.addPlace(GlslLanguage.INSTANCE, range, null, null);
            default -> {
            }
        }
    }
}
