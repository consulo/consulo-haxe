package com.intellij.plugins.haxe.ide.inspections.unused;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.scheme.InspectionManager;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.annotator.HaxeAnnotatingVisitor;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeMethodModel;
import com.intellij.plugins.haxe.v2.buildtools.HaxeMainClasses;
import com.intellij.plugins.haxe.v2.display.HaxeUsageSearch;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiReference;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.content.scope.SearchScope;
import consulo.language.psi.search.ReferencesSearch;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.intellij.plugins.haxe.ide.inspections.unused.HaxeUnusedDeclarationsFixes.createAddKeepMetaFix;
import static com.intellij.plugins.haxe.ide.inspections.unused.HaxeUnusedDeclarationsFixes.createRemoveMethodFix;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiField;
import consulo.language.Language;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.localize.LocalizeValue;
import consulo.language.editor.rawHighlight.HighlightDisplayLevel;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxeUnusedMethodInspection extends LocalInspectionTool {
  // Consulo: registration metadata from upstream plugin.xml
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getShortName() {
    return "HaxeUnusedMethod";
  }

  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("haxe.inspections.unused.method.name");
  }

  @Override
  public LocalizeValue getGroupDisplayName() {
    return HaxeBundle.messageValue("inspections.group.declaration.redundancy");
  }

  @Override
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Override
  public boolean isEnabledByDefault() {
    return true;
  }


    @Nullable
    @Override
    public ProblemDescriptor[] checkFile(PsiFile file, InspectionManager manager, boolean isOnTheFly) {
        if (!(file instanceof HaxeFile)) return null;
        List<HaxeMethodDeclaration> unusedMethodDeclarations = new ArrayList<>();
        new HaxeAnnotatingVisitor() {

            @Override
            public void visitMethodDeclaration(HaxeMethodDeclaration methodDeclaration) {
                if (methodDeclaration.isPublic()) return;
                if (methodDeclaration.isOverride()) return;
                if (implementsAbstractParentMethod(methodDeclaration)) return;
                // registry-known metadata may be consumed invisibly (subsumes the
                // old @:keep/@:op checks); unknown names are likely typos and do
                // not exempt - see HaxeUsageSearch.metadataKeepsAlive
                if (HaxeUsageSearch.metadataKeepsAlive(methodDeclaration)) return;
                if (isGetterOrSetter(methodDeclaration)) return;
                if (isProgramEntryPoint(methodDeclaration)) return;
                Collection<PsiReference> references;
                //  if constructor also check new expressions
                //  NOTE: new expressions are HaxeReference so maybe we could add them
                //        to a reference index and avoid this complexity.
                if(methodDeclaration.isConstructor()) {
                    HaxeClassModel declaringClass = methodDeclaration.getModel().getDeclaringClass();
                    if(declaringClass == null) return;
                    SearchScope searchScope = GlobalSearchScope.projectScope(methodDeclaration.getProject());
                    references = ReferencesSearch.search(declaringClass.haxeClass, searchScope, false)
                            .filtering(psiReference ->
                                    psiReference.getElement().getParent() instanceof HaxeType type
                                                   && type.getParent() instanceof HaxeNewExpression)
                            .findAll();
                    // a new expression found - no further search needed
                    if (!references.isEmpty()) return;
                }

                if (!HaxeUsageSearch.isConsideredUsed(methodDeclaration)) {
                    unusedMethodDeclarations.add(methodDeclaration);
                }

                super.visitMethodDeclaration(methodDeclaration);
            }

        }.visitFile(file);


        final List<ProblemDescriptor> result = new ArrayList<>();
        for (HaxeMethodDeclaration unusedMethod : unusedMethodDeclarations) {
            HaxeComponentName componentName = unusedMethod.getComponentName();
            String nameText = componentName.getText();
            result.add(manager.createProblemDescriptor(
                    componentName,
                    HaxeBundle.message("haxe.inspections.unused.method.description", nameText),
                    new LocalQuickFix[]{
                            createAddKeepMetaFix(nameText),
                            createRemoveMethodFix(nameText)
                    },
                    ProblemHighlightType.LIKE_UNUSED_SYMBOL,
                    isOnTheFly,
                    false
            ));
        }

        return result.isEmpty() ? ProblemDescriptor.EMPTY_ARRAY : ArrayUtil.toObjectArray(result, ProblemDescriptor.class);
    }

    // Haxe does not require the `override` keyword when implementing an `abstract function`
    // from an abstract class parent, so such impls slip past the isOverride() guard. The call
    // site in the parent resolves only to the abstract declaration, making ReferencesSearch
    // return no hits for the concrete impl.
    private static boolean implementsAbstractParentMethod(HaxeMethodDeclaration methodDeclaration) {
        HaxeMethodModel parent = methodDeclaration.getModel().getParentMethod(null);
        return parent != null && parent.isAbstract();
    }

    /** The static main of a class a build starts from: the compiler calls it, no source does. */
    private static boolean isProgramEntryPoint(HaxeMethodDeclaration methodDeclaration) {
        if (!methodDeclaration.getModel().isStaticMain()) return false;
        HaxeClass declaringClass = PsiTreeUtil.getParentOfType(methodDeclaration, HaxeClass.class);
        return declaringClass != null && HaxeMainClasses.isEntryClass(declaringClass);
    }

    private static boolean isGetterOrSetter(HaxeMethodDeclaration methodDeclaration) {
        String name = methodDeclaration.getModel().getName();
        if(name.startsWith("get_") || name.startsWith("set_")) {
            String propertyName = name.substring(4);
            PsiClass containingClass = methodDeclaration.getContainingClass();
            if(containingClass != null) {
                PsiField fieldByName = containingClass.findFieldByName(propertyName, true);
                return fieldByName != null;
            }
        }
        return false;
    }

}
