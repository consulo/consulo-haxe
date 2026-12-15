package com.intellij.plugins.haxe.ide.annotator.semantics;

import consulo.language.inject.InjectedLanguageManager;
import com.intellij.plugins.haxe.lang.parser.HaxePsiDocCommentImpl;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeInactiveBody;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeClassReferenceModel;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import com.intellij.plugins.haxe.v2.display.HaxeGeneratedCodePreview;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiWhiteSpace;
import consulo.language.psi.util.PsiTreeUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


public class AnnotatorUtil {

  /**
   * Common entry guard for semantic annotators: skips elements that are no
   * longer valid, everything while the compiler is the only analysis (see
   * {@link #isStaticAnalysisSuppressed}), elements in generated-code preview
   * files (see {@link #isInGeneratedPreview} for why the preview gets no
   * semantic analysis) and elements in doc-comment code fragments (see
   * {@link #isInDocCodeFragment}). Validity is checked first — an
   * invalidated element cannot be asked for its containing file.
   */
  public static boolean shouldSkip(PsiElement element) {
    return !element.isValid()
           || isStaticAnalysisSuppressed(element)
           || isInGeneratedPreview(element)
           || isInAnalysisExemptCode(element);
  }

  /** The "compiler diagnostics only" setting: the plugin's own analysis stands down project-wide. */
  public static boolean isStaticAnalysisSuppressed(PsiElement element) {
    return HaxeCompilerSettings.getInstance(element.getProject()).isStaticAnalysisSuppressed();
  }

  /**
   * Common entry guard for the color annotators. Validity is checked first —
   * an invalidated element cannot be asked about its tree. Inactive branches
   * are skipped because they get DIMMED colors from
   * HaxeInactiveCodeDimAnnotator; full-strength colors would paint over the
   * dimming.
   */
  public static boolean shouldSkipColorAnnotation(PsiElement element) {
    return !element.isValid() || element instanceof PsiWhiteSpace || isInInactiveBranch(element);
  }

  /**
   * Code that exists for DISPLAY, not compilation: doc-comment code fences
   * and inactive conditional-compilation branches. Semantic analysis there
   * is noise by definition - the code does not participate in the build.
   */
  public static boolean isInAnalysisExemptCode(PsiElement element) {
    return isInDocCodeFragment(element) || isInInactiveBranch(element);
  }

  /** Inside a lazily parsed inactive conditional branch (strict - the branch element itself is not "inside"). */
  public static boolean isInInactiveBranch(PsiElement element) {
    return PsiTreeUtil.getParentOfType(element, HaxeInactiveBody.class) != null;
  }

  /**
   * A doc comment's markdown code fences are language-injected for
   * KDoc-style highlighting only: sample snippets resolve nothing, so
   * semantic errors there would be pure noise.
   */
  public static boolean isInDocCodeFragment(PsiElement element) {
    PsiFile file = element.getContainingFile();
    if (file == null) return false;
    InjectedLanguageManager manager = InjectedLanguageManager.getInstance(file.getProject());
    if (!manager.isInjectedFragment(file)) return false;
    return manager.getInjectionHost(file) instanceof HaxePsiDocCommentImpl;
  }

  /**
   * Semantic annotators (errors/warnings) skip generated-code preview files:
   * the preview is a post-macro reconstruction where unresolvable names are
   * expected, so semantic analysis both wastes work and paints noise. The
   * color annotators do NOT consult this — the preview keeps highlighting.
   */
  public static boolean isInGeneratedPreview(PsiElement element) {
    PsiFile file = element.getContainingFile();
    return file != null && HaxeGeneratedCodePreview.isPreview(file.getVirtualFile());
  }

  /**
   * Whether a build macro rewrites the class: {@code @:build} on the class
   * itself, or {@code @:autoBuild} on a class or interface it extends or
   * implements, at any distance.
   */
  public static boolean hasMacroForCodeGeneration(HaxeClassModel clazz) {
    if (clazz.hasCompileTimeMeta(HaxeMeta.BUILD)) return true;
    List<HaxeClassModel> superTypes = superTypesOf(clazz);
    for (int i = 0; i < superTypes.size(); i++) {
      HaxeClassModel model = superTypes.get(i);
      if (model.hasCompileTimeMeta(HaxeMeta.AUTO_BUILD)) return true;
      for (HaxeClassModel superType : superTypesOf(model)) {
        if (!superTypes.contains(superType)) superTypes.add(superType);
      }
    }
    return false;
  }

  /** The resolved classes and interfaces the model extends or implements. */
  private static List<HaxeClassModel> superTypesOf(HaxeClassModel model) {
    List<HaxeClassReferenceModel> references = new ArrayList<>(model.getExtendingTypes());
    references.addAll(model.getImplementingInterfaces());
    return references.stream()
      .map(HaxeClassReferenceModel::getHaxeClassModel)
      .filter(Objects::nonNull)
      .collect(Collectors.toCollection(ArrayList::new));
  }


}
