package com.intellij.plugins.haxe.ide.lookup;

import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import consulo.application.AllIcons;
import consulo.language.editor.WriteCommandAction;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.ide.documentation.providers.HaxeMetadataDocumentations;

import javax.swing.*;
import consulo.ui.image.Image;

public class HaxeMetadataLookupElement extends LookupElement {

    public final String name;

    private String presentableText;
    private String tailText;
    private String typeText;

    private boolean insertParentheses = false;
    private Image icon;


    public HaxeMetadataLookupElement(HaxeMetadataDocumentations.MetadataInfo docs) {
        this.name = docs.getMetadata();

        this.presentableText = ":" + docs.getMetadata();
        this.tailText = docs.getArguments().isEmpty() ? "" : "(" + String.join(",", docs.getArguments()) + ")";
        this.typeText = Strings.join(docs.getPlatforms(), ", ");

        this.icon = AllIcons.Nodes.Annotationtype;
        this.insertParentheses = !docs.getArguments().isEmpty();
    }

    public HaxeMetadataLookupElement(String presentableText, String tailText, String typeText) {
        this.name = presentableText;

        this.presentableText = presentableText;
        this.tailText = tailText;
        this.typeText = typeText;

        this.icon = AllIcons.Nodes.Annotationtype;
    }

    @Override
    public String getLookupString() {
        return presentableText;
    }

    @Override
    public void renderElement(LookupElementPresentation presentation) {
        presentation.setItemText(presentableText);
        presentation.setTypeText(typeText);
        presentation.setTailText(tailText);
        presentation.setIcon(icon);
    }

    @Override
    public void handleInsert(InsertionContext context) {
        super.handleInsert(context);
        WriteCommandAction.writeCommandAction(context.getProject(), context.getFile()).run(() -> {
            int startOffset = context.getStartOffset();
            int tailOffset = context.getTailOffset();
            Document document = context.getEditor().getDocument();
            // We allow completion for both "@" and "@:", to avoid double colon we delete it if it exists
            TextRange range = new TextRange(startOffset - 1, startOffset);
            if (insertParentheses) {

                document.insertString(tailOffset, "()");
                context.getEditor().getCaretModel().moveToOffset(tailOffset+1);
            }
            if (document.getText(range).equals(":")) {
                document.deleteString(startOffset - 1, startOffset);

                context.commitDocument();
            }
        });
    }
}
