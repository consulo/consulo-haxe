package com.intellij.plugins.haxe.spellchecker;

import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.ide.annotator.semantics.HaxeStringTemplateUtils;
import consulo.language.spellcheker.tokenizer.splitter.PlainTextTokenSplitter;
import consulo.language.spellcheker.tokenizer.splitter.SplitContext;
import org.apache.commons.lang3.StringUtils;

import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HaxeStringTextSplitter extends PlainTextTokenSplitter {

    private static final HaxeStringTextSplitter INSTANCE = new HaxeStringTextSplitter();

    public static HaxeStringTextSplitter getInstance() {
        return INSTANCE;
    }


    @Override
    public void split(SplitContext context, TextRange range) {
        // Consulo: the splitter works on a SplitContext; the template-free text gets a context of its own
        String TextWithoutTemplate = getTextWithoutTemplate(context.getText(), HaxeStringTemplateUtils.longTemplate);
        TextWithoutTemplate = getTextWithoutTemplate(TextWithoutTemplate, HaxeStringTemplateUtils.shortTemplate);
        super.split(SplitContext.of(TextWithoutTemplate, context::addWord), range);
    }

    private String getTextWithoutTemplate(String text, Pattern templatePattern) {
        Matcher matcher = templatePattern.matcher(text);
        return matcher.replaceAll(this::spaceFill);
    }

    private String spaceFill(MatchResult matchResult) {
        String group = matchResult.group();
        return StringUtils.leftPad("", group.length());
    }
}
