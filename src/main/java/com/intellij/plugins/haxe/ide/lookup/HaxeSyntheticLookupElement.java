package com.intellij.plugins.haxe.ide.lookup;

import consulo.language.editor.completion.lookup.InsertionContext;
import com.intellij.plugins.haxe.ide.lookup.indexed.HaxelookupInsertUtil;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import com.intellij.plugins.haxe.lang.psi.fakes.HaxeFakePsiElement;
import lombok.Getter;

import consulo.ui.image.Image;

public class HaxeSyntheticLookupElement extends LookupElement  implements HaxeLookupElement {
  @Getter private final HaxeCompletionPriorityData priority = new HaxeCompletionPriorityData();

  private HaxeFakePsiElement psiElement;

  private String presentableText;
  private String tailText;
  private String typeText;

  private boolean insertParentheses = false;
  private boolean strikeout = false;
  private boolean bold = false;
  private Image icon;



  public HaxeSyntheticLookupElement(HaxeFakePsiElement psiElement, String presentableText, String tailText, String typeText, Image icon, boolean insertParentheses) {
    this.psiElement = psiElement;

    this.insertParentheses = insertParentheses;
    this.presentableText = presentableText;
    this.tailText = tailText;
    this.typeText = typeText;
    this.icon = icon;
  }


  @Override
  public String getLookupString() {
    return presentableText;
  }

  @Override
  public void renderElement(LookupElementPresentation presentation) {
    presentation.setItemText(presentableText);
    presentation.setStrikeout(strikeout);
    presentation.setItemTextBold(bold);
    presentation.setIcon(icon);
    presentation.setTypeText(typeText);

    if (tailText != null) presentation.setTailText(tailText, true);

  }


  @Override
  public void handleInsert(InsertionContext context) {
      if(insertParentheses) {
        HaxelookupInsertUtil.insertParentheses(context, this, true, false); // Consulo: JavaCompletionUtil is not available
      }
  }


  @Override
  public Object getObject() {
    return psiElement;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o instanceof HaxeSyntheticLookupElement lookupElement) {
      return psiElement.equals(lookupElement.psiElement);
    }else {
      return false;
    }
  }

  @Override
  public int hashCode() {
    return psiElement.hashCode();
  }
}
