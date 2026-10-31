package com.intellij.plugins.haxe.ide.documentation.providers;

import consulo.application.AllIcons;
import com.intellij.model.Pointer;
import consulo.document.util.TextRange;
import consulo.application.util.HtmlBuilder;
import consulo.application.util.HtmlChunk;
import com.intellij.openapi.util.text.Strings;
import com.intellij.platform.backend.documentation.DocumentationResult;
import com.intellij.platform.backend.documentation.DocumentationTarget;
import com.intellij.platform.backend.presentation.TargetPresentation;
import com.intellij.plugins.haxe.ide.documentation.HaxeDocumentationRenderer;
import com.intellij.plugins.haxe.ide.lookup.HaxeMetadataLookupElement;
import consulo.language.psi.PsiFile;
import org.jspecify.annotations.Nullable;

import java.util.List;

class HaxeMetadataDocumentationTarget implements DocumentationTarget {
    private final PsiFile psiFile;
    private final TextRange rangeInFile;
    private final HaxeMetadataLookupElement element;
    private final String name;

    public HaxeMetadataDocumentationTarget(PsiFile psiFile, TextRange rangeInFile, HaxeMetadataLookupElement element) {
        this.name = element.name;

        this.psiFile = psiFile;
        this.rangeInFile = rangeInFile;
        this.element = element;
    }
    public HaxeMetadataDocumentationTarget(PsiFile psiFile, TextRange rangeInFile, String name) {
        this.name = name;

        this.psiFile = psiFile;
        this.rangeInFile = rangeInFile;
        this.element = null;
    }

    @Override
    public TargetPresentation computePresentation() {
        return TargetPresentation.builder("").presentation();
    }

    @Override
    public Pointer<? extends DocumentationTarget> createPointer() {
        if(element != null) {
            return Pointer.fileRangePointer(psiFile, rangeInFile, (psiFile1, rangeInFile1) -> new HaxeMetadataDocumentationTarget(psiFile1, rangeInFile1, element));
        }else {
            return Pointer.fileRangePointer(psiFile, rangeInFile, (psiFile1, rangeInFile1) -> new HaxeMetadataDocumentationTarget(psiFile1, rangeInFile1, name));
        }
    }

    @Override
    public @Nullable DocumentationResult computeDocumentation() {
        HaxeMetadataDocumentations.MetadataInfo docs = HaxeMetadataDocumentations.getDocsFor(name);
        if(docs == null) return  null;
        return DocumentationResult.documentation(render(docs));
    }

    private  String render(HaxeMetadataDocumentations.MetadataInfo info) {
        HaxeDocumentationRenderer renderer = psiFile.getProject().getService(HaxeDocumentationRenderer.class);
        return new HtmlBuilder()
                .append(HtmlChunk.icon("AllIcons.Nodes.Annotationtype", AllIcons.Nodes.Annotationtype)).nbsp(1)
                .append(info.getMetadata()).append(renderArgs(info.getArguments()))
                .hr()
                .br()
                .append(HtmlChunk.raw(renderer.parseAndRender(info.getDescription())))
                .br()
                .hr()
                .append(createPlatformFooter(info))
                .toString();
    }

    private static HtmlChunk createPlatformFooter(HaxeMetadataDocumentations.MetadataInfo info) {
        return HtmlChunk.span().addText("Platforms: " + Strings.join(info.getPlatforms(),",")).italic();
    }

    private static HtmlChunk renderArgs(List<String> arguments) {
        if(arguments.isEmpty()) return HtmlChunk.empty();
        return HtmlChunk.span().addText(" ( "+Strings.join(arguments, ", ")+" )").italic();
    }

}
