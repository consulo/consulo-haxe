package com.intellij.plugins.haxe.ide.documentation.providers;

import com.intellij.plugins.haxe.ide.documentation.HaxeDocumentationRenderer;
import com.intellij.plugins.haxe.ide.lookup.HaxeMetadataLookupElement;
import consulo.application.util.HtmlBuilder;
import consulo.application.util.HtmlChunk;
import consulo.language.impl.psi.FakePsiElement;
import consulo.language.psi.PsiElement;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Consulo: upstream's DocumentationTarget (IntelliJ's documentation backend) does not exist here; the target is a
 * fake PSI element that {@link HaxeMetadataDocumentationProvider} hands to the platform and later renders.
 */
class HaxeMetadataDocumentationTarget extends FakePsiElement {
    private final PsiElement context;
    private final @Nullable HaxeMetadataLookupElement element;
    private final String name;

    public HaxeMetadataDocumentationTarget(PsiElement context, HaxeMetadataLookupElement element) {
        this.name = element.name;

        this.context = context;
        this.element = element;
    }
    public HaxeMetadataDocumentationTarget(PsiElement context, String name) {
        this.name = name;

        this.context = context;
        this.element = null;
    }

    @Override
    public PsiElement getParent() {
        return context;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isValid() {
        return context.isValid();
    }

    public @Nullable String computeDocumentation() {
        HaxeMetadataDocumentations.MetadataInfo docs = HaxeMetadataDocumentations.getDocsFor(name);
        if(docs == null) return  null;
        return render(docs);
    }

    private  String render(HaxeMetadataDocumentations.MetadataInfo info) {
        HaxeDocumentationRenderer renderer = context.getProject().getService(HaxeDocumentationRenderer.class);
        return new HtmlBuilder()
                // Consulo: HtmlChunk has no icons, upstream showed AllIcons.Nodes.Annotationtype here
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
        return HtmlChunk.span().addText("Platforms: " + String.join(",", info.getPlatforms())).italic();
    }

    private static HtmlChunk renderArgs(List<String> arguments) {
        if(arguments.isEmpty()) return HtmlChunk.empty();
        return HtmlChunk.span().addText(" ( "+String.join(", ", arguments)+" )").italic();
    }

}
