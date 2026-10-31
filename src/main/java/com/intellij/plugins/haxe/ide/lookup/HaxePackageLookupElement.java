package com.intellij.plugins.haxe.ide.lookup;

import consulo.language.editor.AutoPopupController;
import consulo.language.editor.completion.lookup.InsertionContext;
import consulo.language.editor.completion.lookup.LookupElement;
import consulo.language.editor.completion.lookup.LookupElementPresentation;
import consulo.language.editor.completion.lookup.TailType;
import consulo.language.psi.PsiPackage;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.util.lang.StringUtil;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;


// Consulo: PackageLookupItem is Java plugin API; its behavior is inlined here
public class HaxePackageLookupElement extends LookupElement implements HaxeLookupElement {
  @Getter private final HaxeCompletionPriorityData priority = new HaxeCompletionPriorityData();
  private final PsiPackage aPackage;

  public static Collection<HaxePackageLookupElement>  convert(PsiPackage[] packages) {
    final List<HaxePackageLookupElement> result = new ArrayList<>();
    for (PsiPackage aPackage : packages) {
        result.add(new HaxePackageLookupElement(aPackage));
    }
    return result;
  }


  public HaxePackageLookupElement(PsiPackage aPackage) {
    this.aPackage = aPackage;
  }

  @Override
  public String getLookupString() {
    return StringUtil.notNullize(aPackage.getName());
  }

  @Override
  public void renderElement(LookupElementPresentation presentation) {
    super.renderElement(presentation);
    presentation.setItemText(getLookupString() + ".");
    presentation.setIcon(PlatformIconGroup.nodesPackage());
  }

  @Override
  public void handleInsert(InsertionContext context) {
    context.setAddCompletionChar(false);
    TailType.DOT.processTail(context.getEditor(), context.getTailOffset());
    AutoPopupController.getInstance(context.getProject()).scheduleAutoPopup(context.getEditor());
  }

  @Override
  public Object getObject() {
    return aPackage;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof HaxePackageLookupElement)) return false;

    return aPackage.equals(((HaxePackageLookupElement)o).aPackage);
  }

  @Override
  public int hashCode() {
    return aPackage.hashCode();
  }
}
