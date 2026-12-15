package com.intellij.plugins.haxe.lang.parser;

import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeStringLiteralImpl;
import consulo.language.psi.AbstractElementManipulator;
import consulo.annotation.component.ExtensionImpl;

/** Edits a string literal's content, the text between its quotes, by reparsing the whole literal. */
@ExtensionImpl
public class HaxeStringLiteralManipulator extends AbstractElementManipulator<HaxeStringLiteralImpl> {
  @Override
  public Class<HaxeStringLiteralImpl> getElementClass() {
    return HaxeStringLiteralImpl.class;
  }


  /** An unterminated literal's content runs to its end. */
  @Override
  public TextRange getRangeInElement(HaxeStringLiteralImpl element) {
    String text = element.getText();
    boolean closed = text.length() > 1 && text.charAt(text.length() - 1) == text.charAt(0);
    return new TextRange(1, closed ? text.length() - 1 : text.length());
  }

  // TODO: escape newContent for the literal's quote style (backslash, the quote char, $ inside single quotes)
  @Override
  public HaxeStringLiteralImpl handleContentChange(HaxeStringLiteralImpl element, TextRange range,
                                                   String newContent) {
    String newText = range.replace(element.getText(), newContent);
    return (HaxeStringLiteralImpl)element.updateText(newText);
  }
}
