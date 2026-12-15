package com.intellij.plugins.haxe.ide.editor;

import consulo.undoRedo.CommandProcessor;
import consulo.document.Document;
import consulo.language.psi.ElementColorProvider;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxePsiToken;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPointerManager;
import consulo.language.psi.SmartPsiElementPointer;
import consulo.language.impl.psi.LeafPsiElement;
import org.jspecify.annotations.Nullable;

import java.util.regex.Pattern;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.LITHEX;
import consulo.annotation.component.ExtensionImpl;
import consulo.ui.color.ColorValue;
import consulo.ui.color.RGBColor;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;

/** Colour swatches for six-digit hex literals; the marker sits on the literal token, as line markers must. */
@ExtensionImpl
public class HaxeColorProvider implements ElementColorProvider {
  // Consulo: ElementColorProvider is language scoped
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }


  // a six-digit hex literal (0xRRGGBB) in either case; shorter literals and ones carrying alpha are not colors
  private static final Pattern COLOR_LITERAL = Pattern.compile("^0x[0-9a-f]{6}$", Pattern.CASE_INSENSITIVE);
  // The colour picker keeps the element it was opened on and hands it to every
  // pick, but replacing a leaf's text replaces the leaf, so from the second pick
  // on that element is dead. A pointer created on the first pick and stored on
  // it follows the literal across replacements.
  private static final Key<SmartPsiElementPointer<PsiElement>> LIVE_LITERAL = Key.create("haxe.color.live.literal");

  @Override
  public @Nullable ColorValue getColorFrom(PsiElement element) {
    if (!isColorLiteral(element)) return null;
    return RGBColor.fromRGBValue(Integer.parseInt(element.getText().substring(2), 16));
  }

  @Override
  public void setColorTo(PsiElement element, ColorValue colorValue) {
    RGBColor color = colorValue.toRGB();
    PsiElement literal = liveLiteral(element);
    if (!(literal instanceof LeafPsiElement leaf)) return;
    Project project = leaf.getProject();
    String hexColor = String.format("0x%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    Document document = PsiDocumentManager.getInstance(project).getDocument(leaf.getContainingFile());

    Runnable command = () -> leaf.replaceWithText(hexColor);
    CommandProcessor.getInstance()
      .executeCommand(project, command, HaxeBundle.message("haxe.editor.change.color.command"), null, document);
  }

  /** The literal as it is now, reached through the pointer the first pick left on the picker's element. */
  @Nullable
  private static PsiElement liveLiteral(PsiElement element) {
    SmartPsiElementPointer<PsiElement> pointer = element.getUserData(LIVE_LITERAL);
    if (pointer == null) {
      if (!element.isValid()) return null;
      pointer = SmartPointerManager.createPointer(element);
      element.putUserData(LIVE_LITERAL, pointer);
    }
    PsiElement live = pointer.getElement();
    return live != null && isColorLiteral(live) ? live : null;
  }

  private static boolean isColorLiteral(PsiElement element) {
    return element instanceof HaxePsiToken token
           && token.getTokenType() == LITHEX
           && COLOR_LITERAL.matcher(token.getText()).matches();
  }
}
