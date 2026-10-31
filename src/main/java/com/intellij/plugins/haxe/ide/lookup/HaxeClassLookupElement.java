package com.intellij.plugins.haxe.ide.lookup;

import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import consulo.navigation.ItemPresentation;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import consulo.haxe.java.psi.PsiClass;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import icons.HaxeIcons;
import lombok.Getter;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.intellij.plugins.haxe.ide.lookup.lookupItemImportUtil.addImportIfNecessary;
import consulo.ui.image.Image;

public class HaxeClassLookupElement extends LookupElement implements HaxePsiLookupElement {
  @Getter private final HaxeCompletionPriorityData priority = new HaxeCompletionPriorityData();
  private final HaxeComponentName myComponentName;
  private final HaxeClass haxeClass;
  @Getter private HaxeClassModel model;
  @Getter private final HaxeComponentType type;


  private String presentableText;
  private String tailText;
  private boolean strikeout = false;
  private boolean bold = false;
  private boolean presentationCalculated = false;
  private Image icon = null;

  public static Collection<HaxeClassLookupElement> convert(PsiClass[] classes) {
    final List<HaxeClassLookupElement> result = new ArrayList<>();
    for (PsiClass aClass : classes) {
      if (aClass instanceof HaxeClass haxeClass)
        result.add(new HaxeClassLookupElement(haxeClass, haxeClass.getComponentName()));
    }

    return result;
  }

  public HaxeClassLookupElement(HaxeClass haxeClass, HaxeComponentName name) {
    this.myComponentName = name;
    this.haxeClass = haxeClass;
    this.type = haxeClass.getComponentType();
  }

  @Override
  public String getLookupString() {
    return haxeClass.getName();
  }

  @Override
  public void renderElement(LookupElementPresentation presentation) {
    if (!presentationCalculated) {
      calculatePresentation();
      presentationCalculated = true;
    }
    presentation.setItemText(presentableText);
    presentation.setStrikeout(strikeout);
    presentation.setItemTextBold(bold);
    presentation.setIcon(icon);
    //presentation.setTailText(tailText, true);
  }

  private void calculatePresentation() {
    final ItemPresentation myComponentNamePresentation = myComponentName.getPresentation();
    if (myComponentNamePresentation == null) {
      presentableText = getLookupString();
      return;
    }

    model = haxeClass.getModel();
    if (model == null) {
      presentableText = myComponentNamePresentation.getPresentableText().get();
    }
    else {
      presentableText = model.getName();
      strikeout = model.hasCompileTimeMeta(HaxeMeta.DEPRECATED);
      if (model.isEnum()) icon = HaxeIcons.Enum;
      else if (model.isTypedef()) icon = HaxeIcons.Typedef;
      else if (model.isInterface()) icon = HaxeIcons.Interface;
      else  icon = HaxeIcons.Class;
    }
  }

  @Override
  public void handleInsert(InsertionContext context) {
    if(!isPartOfChain(context)){
      addImportIfNecessary(context, haxeClass, haxeClass.getQualifiedName());
    }
  }

  private static boolean isPartOfChain(InsertionContext context) {
    PsiFile file = context.getFile();
    PsiElement element = file.findElementAt(context.getStartOffset());
    if(element == null) return false;
    return PsiTreeUtil.getParentOfType(element, HaxeReferenceExpression.class) != null;
  }

  @Override
  public String deduplicateKey() {
    return haxeClass.getQualifiedName();
  }

  @Override
  public Object getObject() {
    return myComponentName;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof HaxeClassLookupElement)) return false;

    return myComponentName.equals(((HaxeClassLookupElement)o).myComponentName);
  }

  @Override
  public int hashCode() {
    return myComponentName.hashCode();
  }

}
