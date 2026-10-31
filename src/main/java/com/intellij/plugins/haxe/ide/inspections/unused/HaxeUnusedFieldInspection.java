package com.intellij.plugins.haxe.ide.inspections.unused;

import consulo.language.editor.inspection.LocalInspectionTool;
import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import consulo.language.editor.inspection.ProblemHighlightType;
import consulo.language.editor.inspection.scheme.InspectionManager;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.annotator.HaxeAnnotatingVisitor;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeFieldDeclaration;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.v2.display.HaxeUsageSearch;
import consulo.language.psi.PsiFile;
import consulo.util.collection.ArrayUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.intellij.plugins.haxe.ide.inspections.unused.HaxeUnusedDeclarationsFixes.createAddKeepMetaFix;
import static com.intellij.plugins.haxe.ide.inspections.unused.HaxeUnusedDeclarationsFixes.createRemoveFieldFix;

public class HaxeUnusedFieldInspection extends LocalInspectionTool {

    @Nullable
    @Override
    public ProblemDescriptor[] checkFile(PsiFile file, InspectionManager manager, boolean isOnTheFly) {
        if (!(file instanceof HaxeFile)) return null;
        List<HaxeFieldDeclaration> unusedFieldDeclarations = new ArrayList<>();
        new HaxeAnnotatingVisitor() {


            @Override
            public void visitFieldDeclaration(HaxeFieldDeclaration fieldDeclaration) {
                if (fieldDeclaration.isPublic()) return;
                if (fieldDeclaration.isOverride()) return;
                // registry-known metadata may be consumed invisibly (subsumes the
                // old @:keep check); unknown names are likely typos and do not
                // exempt - see HaxeUsageSearch.metadataKeepsAlive
                if (HaxeUsageSearch.metadataKeepsAlive(fieldDeclaration)) return;

                if (!HaxeUsageSearch.isConsideredUsed(fieldDeclaration)) {
                    unusedFieldDeclarations.add(fieldDeclaration);
                }
            }

        }.visitFile(file);


        final List<ProblemDescriptor> result = new ArrayList<>();
        for (HaxeFieldDeclaration unusedField : unusedFieldDeclarations) {
            HaxeComponentName componentName = unusedField.getComponentName();
            String nameText = componentName.getText();
            result.add(manager.createProblemDescriptor(
                    componentName,
                    HaxeBundle.message("haxe.inspections.unused.field.description", nameText),
                    new LocalQuickFix[]{
                            createAddKeepMetaFix(nameText),
                            createRemoveFieldFix(nameText)
                    },
                    ProblemHighlightType.LIKE_UNUSED_SYMBOL,
                    isOnTheFly,
                    false
            ));
        }

        return result.isEmpty() ? ProblemDescriptor.EMPTY_ARRAY : ArrayUtil.toObjectArray(result, ProblemDescriptor.class);
    }

}
