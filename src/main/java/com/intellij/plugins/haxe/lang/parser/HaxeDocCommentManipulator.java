package com.intellij.plugins.haxe.lang.parser;

import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.psi.AbstractElementManipulator;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import consulo.annotation.component.ExtensionImpl;

/**
 * Writes edits made inside a doc comment's injected code fragments back into
 * the comment: the changed range is spliced into the comment text and the
 * whole comment is reparsed from a dummy file.
 */
@ExtensionImpl
public class HaxeDocCommentManipulator extends AbstractElementManipulator<HaxePsiDocCommentImpl> {
  @Override
  public Class<HaxePsiDocCommentImpl> getElementClass() {
    return HaxePsiDocCommentImpl.class;
  }


  @Override
  public HaxePsiDocCommentImpl handleContentChange(HaxePsiDocCommentImpl element,
                                                   TextRange range,
                                                   String newContent) throws IncorrectOperationException {
    String oldText = element.getText();
    String newText = oldText.substring(0, range.getStartOffset()) + newContent + oldText.substring(range.getEndOffset());

    PsiFile dummyFile = HaxeElementGenerator.createDummyFile(element.getProject(), newText + "\nclass DocOwner {}");
    HaxePsiDocCommentImpl newComment = PsiTreeUtil.findChildOfType(dummyFile, HaxePsiDocCommentImpl.class);
    if (newComment == null) {
      throw new IncorrectOperationException("edited text is no longer a doc comment");
    }
    return (HaxePsiDocCommentImpl)element.replace(newComment);
  }
}
