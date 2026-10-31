package com.intellij.plugins.haxe.ide.annotator.semantics;

import consulo.language.editor.intention.IntentionAction;
import consulo.document.Document;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.metadata.HaxeMetadataList;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.metadata.util.HaxeMetadataUtils;
import com.intellij.plugins.haxe.model.HaxeDocumentModel;
import com.intellij.plugins.haxe.model.fixer.HaxeFixer;
import com.intellij.plugins.haxe.v2.compiler.HaxeLanguageLevel;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Quick fixes converting between pre-4.0 syntax and its replacement, in both
 * directions: metadata forms to keywords ({@code @:enum abstract} to
 * {@code enum abstract}, {@code @:final} to {@code final}, {@code @:extern}
 * to {@code extern}) and the renamed std APIs ({@code Std.is} to
 * {@code Std.isOfType} and friends). Shared by the static language-level
 * annotators and the compiler-diagnostics annotator.
 *
 * All fixes are document-text surgery: the edits are computed up front from
 * the current PSI ranges and applied back-to-front, so an earlier edit can
 * never shift a later range. Metadata is always inserted at the DECLARATION
 * start — the compiler only accepts metadata before all modifiers.
 */
public final class HaxeSyntaxMigrationFixes {

  /** The replacement's arrival {@code level}; below it the old spelling is the only one. */
  public record ApiMigration(HaxeLanguageLevel level, String replacement) {
  }

  /// Old API spelling -> its replacement (deprecated once the replacement exists).
  /// Deliberately text-based, like the annotator consuming it: the spellings
  /// are stable and a shadowing local would false-positive either way. The
  /// compiler-diagnostics filter reads the same table.
  public static final Map<String, ApiMigration> DEPRECATED_APIS = Map.of(
    "Std.is", new ApiMigration(HaxeLanguageLevel.HAXE_4_1, "Std.isOfType"),
    "Std.instance", new ApiMigration(HaxeLanguageLevel.HAXE_4_0, "Std.downcast"),
    "__js__", new ApiMigration(HaxeLanguageLevel.HAXE_4_0, "js.Syntax.code"),
    "__php__", new ApiMigration(HaxeLanguageLevel.HAXE_4_0, "php.Syntax.code"));

  /// Pre-4.0 metadata spelling -> the keyword form that replaced it.
  public static final Map<String, ApiMigration> DEPRECATED_METADATA = Map.of(
    "@:enum abstract", new ApiMigration(HaxeLanguageLevel.HAXE_4_0, "enum abstract"),
    "@:final", new ApiMigration(HaxeLanguageLevel.HAXE_4_0, "final"),
    "@:extern", new ApiMigration(HaxeLanguageLevel.HAXE_4_0, "extern"));

  /// Modern API spelling -> the pre-replacement form usable below its arrival
  /// level: DEPRECATED_APIS inverted. The Syntax.code downgrades prepend
  /// `untyped`: the magic identifiers only exist in untyped context (a
  /// redundant repeated untyped stays valid).
  public static final Map<String, ApiMigration> MODERN_APIS = invert(DEPRECATED_APIS);

  private record Edit(TextRange range, String replacement) {
  }

  private HaxeSyntaxMigrationFixes() {
  }

  private static Map<String, ApiMigration> invert(Map<String, ApiMigration> deprecated) {
    Map<String, ApiMigration> modern = new HashMap<>();
    for (Map.Entry<String, ApiMigration> entry : deprecated.entrySet()) {
      ApiMigration migration = entry.getValue();
      modern.put(migration.replacement(), new ApiMigration(migration.level(), downgradeSpelling(entry.getKey())));
    }
    return Map.copyOf(modern);
  }

  // the untyped target-syntax identifiers (__js__ ...) only exist in untyped context
  private static String downgradeSpelling(String oldSpelling) {
    return oldSpelling.startsWith("__") ? "untyped " + oldSpelling : oldSpelling;
  }

  // ---- forward: metadata form -> keyword form ----

  /**
   * Converts a {@code @:enum}/{@code @:final}/{@code @:extern} metadata to
   * its keyword form; null when the meta is none of those or sits on a
   * construct the keyword cannot express.
   */
  @Nullable
  public static HaxeFixer modernizeMetaFix(HaxeMeta meta) {
    PsiElement associated = HaxeMetadataUtils.getAssociatedElement(meta);
    if (associated == null) return null;

    if (meta.isType(HaxeMeta.ENUM)) {
      // `enum` must sit directly before `abstract`, not at the declaration start
      PsiElement abstractToken = abstractKeywordOf(associated);
      if (abstractToken == null) return null;
      return metaToKeywordFix(meta, "enum abstract", insertion(abstractToken.getTextRange().getStartOffset(), "enum "));
    }
    if (meta.isType(HaxeMeta.FINAL)) {
      // on a field the keyword REPLACES `var`; on classes/methods it is a new modifier
      PsiElement varToken = mutabilityVarTokenOf(associated);
      Edit keywordEdit = varToken != null
                         ? new Edit(varToken.getTextRange(), "final")
                         : insertion(associated.getTextRange().getStartOffset(), "final ");
      return metaToKeywordFix(meta, "final", keywordEdit);
    }
    if (meta.isType(HaxeMeta.EXTERN)) {
      return metaToKeywordFix(meta, "extern", insertion(associated.getTextRange().getStartOffset(), "extern "));
    }
    return null;
  }

  // ---- backward: keyword form -> metadata form (for pre-4.0 levels) ----

  /** {@code enum abstract} -> {@code @:enum abstract}; token is the KENUM leaf. */
  @Nullable
  public static HaxeFixer enumKeywordDowngradeFix(PsiElement enumToken) {
    HaxeAbstractTypeDeclaration declaration = PsiTreeUtil.getParentOfType(enumToken, HaxeAbstractTypeDeclaration.class);
    return declaration == null ? null : keywordToMetaFix(enumToken, "@:enum", declaration);
  }

  /**
   * Downgrades a {@code final} keyword: fields and locals become {@code var}
   * (3.4 has no immutable bindings), classes and methods get {@code @:final}.
   */
  @Nullable
  public static HaxeFixer finalKeywordDowngradeFix(PsiElement finalToken) {
    if (finalToken.getParent() instanceof HaxeMutabilityModifier) {
      String fixText = HaxeBundle.message("haxe.quickfix.replace.with", "var");
      TextRange tokenRange = finalToken.getTextRange();
      return HaxeFixer.create(fixText, () -> apply(finalToken, List.of(new Edit(tokenRange, "var"))));
    }
    PsiElement declaration = modifierDeclarationOf(finalToken);
    return declaration == null ? null : keywordToMetaFix(finalToken, "@:final", declaration);
  }

  /** {@code extern} member modifier -> {@code @:extern}; token is the KEXTERN leaf. */
  @Nullable
  public static HaxeFixer externModifierDowngradeFix(PsiElement externToken) {
    PsiElement declaration = modifierDeclarationOf(externToken);
    return declaration == null ? null : keywordToMetaFix(externToken, "@:extern", declaration);
  }

  // ---- API references ----

  public static HaxeFixer replaceReferenceFix(HaxeReferenceExpression reference, String replacement) {
    String fixText = HaxeBundle.message("haxe.quickfix.replace.with", replacement);
    return HaxeFixer.create(fixText, () -> apply(reference, List.of(new Edit(reference.getTextRange(), replacement))));
  }

  // ---- entry point for compiler diagnostics ----

  /**
   * The modernize fix for whatever deprecated construct the diagnostic range
   * points at — a metadata form, the declaration carrying one, or a renamed
   * std API reference; null when nothing recognizable is there.
   */
  @Nullable
  public static IntentionAction modernizeFixAt(PsiFile file, TextRange range) {
    PsiElement at = file.findElementAt(range.getStartOffset());
    if (at == null) return null;

    HaxeMeta meta = PsiTreeUtil.getParentOfType(at, HaxeMeta.class, false);
    if (meta != null) return modernizeMetaFix(meta);

    // the compiler may anchor the deprecation on the declaration, not the meta
    HaxeAbstractTypeDeclaration abstractDeclaration =
      PsiTreeUtil.getParentOfType(at, HaxeAbstractTypeDeclaration.class, false);
    if (abstractDeclaration != null) {
      HaxeMetadataList enumMetas = HaxeMetadataUtils.getMetadataList(abstractDeclaration, HaxeMeta.COMPILE_TIME, HaxeMeta.ENUM);
      if (!enumMetas.isEmpty()) return modernizeMetaFix(enumMetas.getFirst());
    }

    HaxeReferenceExpression reference = outermostReferenceOf(at);
    if (reference != null) {
      ApiMigration api = DEPRECATED_APIS.get(reference.getText());
      if (api != null) return replaceReferenceFix(reference, api.replacement());
    }
    return null;
  }

  // ---- mechanics ----

  private static HaxeFixer metaToKeywordFix(HaxeMeta meta, String keywordForm, Edit keywordEdit) {
    String fixText = HaxeBundle.message("haxe.quickfix.replace.with", keywordForm);
    return HaxeFixer.create(fixText, () -> {
      TextRange metaRange = withTrailingSpace(meta.getContainer());
      apply(meta, List.of(new Edit(metaRange, ""), keywordEdit));
    });
  }

  private static HaxeFixer keywordToMetaFix(PsiElement keywordToken, String metaText,
                                            PsiElement declaration) {
    String fixText = HaxeBundle.message("haxe.quickfix.replace.with", metaText);
    return HaxeFixer.create(fixText, () -> {
      Edit removeKeyword = new Edit(withTrailingSpace(keywordToken), "");
      Edit insertMeta = insertion(declaration.getTextRange().getStartOffset(), metaText + " ");
      apply(keywordToken, List.of(removeKeyword, insertMeta));
    });
  }

  /** The declaration a member/class modifier token belongs to — where inserted metadata must go. */
  @Nullable
  private static PsiElement modifierDeclarationOf(PsiElement modifierToken) {
    return PsiTreeUtil.getParentOfType(modifierToken,
                                       HaxeMethodDeclaration.class, HaxeFieldDeclaration.class,
                                       HaxeClassDeclaration.class, HaxeAbstractTypeDeclaration.class,
                                       HaxeModuleMethodDeclaration.class, HaxeModuleFieldDeclaration.class,
                                       HaxeExternClassDeclaration.class);
  }

  /** The {@code abstract} keyword token of an abstract declaration, or null. */
  @Nullable
  private static PsiElement abstractKeywordOf(PsiElement associated) {
    HaxeAbstractClassType classType = PsiTreeUtil.findChildOfType(associated, HaxeAbstractClassType.class);
    if (classType == null) return null;
    var token = classType.getNode().findChildByType(HaxeTokenTypes.KABSTRACT);
    return token == null ? null : token.getPsi();
  }

  /** The {@code var} token of the associated field's mutability modifier, or null when not a var field. */
  @Nullable
  private static PsiElement mutabilityVarTokenOf(PsiElement associated) {
    HaxeMutabilityModifier mutability = PsiTreeUtil.findChildOfType(associated, HaxeMutabilityModifier.class);
    if (mutability == null) return null;
    var token = mutability.getNode().findChildByType(HaxeTokenTypes.KVAR);
    return token == null ? null : token.getPsi();
  }

  /** The widest reference chain containing {@code element} ({@code Std.is}, not {@code Std}). */
  @Nullable
  private static HaxeReferenceExpression outermostReferenceOf(PsiElement element) {
    HaxeReferenceExpression reference = PsiTreeUtil.getParentOfType(element, HaxeReferenceExpression.class, false);
    while (reference != null && reference.getParent() instanceof HaxeReferenceExpression parent) {
      reference = parent;
    }
    return reference;
  }

  private static Edit insertion(int offset, String text) {
    return new Edit(TextRange.from(offset, 0), text);
  }

  private static TextRange withTrailingSpace(PsiElement element) {
    TextRange range = element.getTextRange();
    CharSequence text = element.getContainingFile().getViewProvider().getContents();
    int end = range.getEndOffset();
    while (end < text.length() && (text.charAt(end) == ' ' || text.charAt(end) == '\t')) {
      end++;
    }
    return new TextRange(range.getStartOffset(), end);
  }

  private static void apply(PsiElement context, List<Edit> edits) {
    Document document = HaxeDocumentModel.fromElement(context).getDocument();
    List<Edit> backToFront = new ArrayList<>(edits);
    backToFront.sort(Comparator.comparingInt((Edit edit) -> edit.range().getStartOffset()).reversed());
    for (Edit edit : backToFront) {
      document.replaceString(edit.range().getStartOffset(), edit.range().getEndOffset(), edit.replacement());
    }
  }
}
