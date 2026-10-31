package com.intellij.plugins.haxe.ide.completion;

import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.document.Document;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeReference;
import com.intellij.plugins.haxe.metadata.psi.HaxeMetadataCompileTimeMeta;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTypeName;
import com.intellij.plugins.haxe.model.HaxeBaseMemberModel;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.List;

import static com.intellij.plugins.haxe.metadata.psi.HaxeMeta.NULL_SAFETY;
import static com.intellij.plugins.haxe.util.HaxeResolveUtil.findClassByQName;

public class HaxeCompletionUtil {
  public static void flushChanges(Project project, Document document) {
    PsiDocumentManager instance = PsiDocumentManager.getInstance(project);
    instance.doPostponedOperationsAndUnblockDocument(document);
    instance.commitDocument(document);
  }

  public static void reformatAndAdjustIndent(InsertionContext context, TextRange range) {
    Editor editor = context.getEditor();
    Project project = editor.getProject();
    PsiFile file = context.getFile();

    CodeStyleManager styleManager = CodeStyleManager.getInstance(project);
    styleManager.reformatRange(file, range.getStartOffset(), range.getEndOffset());
    styleManager.adjustLineIndent(file, editor.getCaretModel().getOffset());
  }
  public static void reformatAndAdjustIndent(PsiFile file, Editor editor, TextRange range) {
    Project project = file.getProject();

    CodeStyleManager styleManager = CodeStyleManager.getInstance(project);
    styleManager.reformatRange(file, range.getStartOffset(), range.getEndOffset());
    styleManager.adjustLineIndent(file, editor.getCaretModel().getOffset());
  }

  public static boolean isPreviousTextHash(PsiElement position) {
    TextRange range = position.getTextRange();
    Document document = position.getContainingFile().getFileDocument();
    int offset = range.getStartOffset();
    if(offset == 0) return false;
    TextRange previousCharRange = new TextRange(offset - 1, offset);
    String previousChar = document.getText(previousCharRange);
    return previousChar.equals("#");
  }

  public static boolean isInReferenceChain(PsiElement position) {
    HaxeReference reference = PsiTreeUtil.getParentOfType(position, HaxeReference.class);
    if(reference != null) {
      return reference.getChildren().length > 1;
    }
    return false;
  }

  public static boolean isInMetadataOfType(PsiElement position, HaxeMetadataTypeName typeName) {
    HaxeMetadataCompileTimeMeta parentMeta = PsiTreeUtil.getParentOfType(position, HaxeMetadataCompileTimeMeta.class);
    if (parentMeta != null && parentMeta.isType(typeName)) {
      return true;
    }
    return false;
  }
}
