package com.intellij.plugins.haxe.ide.quickfix;

import consulo.language.editor.inspection.LocalQuickFix;
import consulo.language.editor.inspection.ProblemDescriptor;
import com.intellij.codeInspection.util.IntentionFamilyName;
import consulo.undoRedo.CommandProcessor;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.ide.HaxeFileTemplateUtil;
import com.intellij.plugins.haxe.ide.quickfix.typedialog.HaxeCreateTypeDialogBuilder;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeIdentifier;
import consulo.language.psi.PsiElement;
import consulo.language.psi.SmartPsiElementPointer;

import static com.intellij.plugins.haxe.ide.HaxeFileTemplateUtil.CLASS_TEMPLATE;
import static consulo.language.psi.SmartPointerManager.createPointer;

/** Creates the unresolved type as a new file in the identifier's package. */
public class HaxeIntroduceTypeNewFileQuickFix implements LocalQuickFix {

    protected final SmartPsiElementPointer<HaxeIdentifier> myPsiTargetPointer;

    public HaxeIntroduceTypeNewFileQuickFix(HaxeIdentifier identifier) {
        myPsiTargetPointer = createPointer(identifier);
    }

    @Override
    public @IntentionFamilyName String getFamilyName() {
        return HaxeBundle.message("haxe.quickfix.create.type.in.new.file");
    }

    @Override
    public void applyFix(Project project, ProblemDescriptor descriptor) {
        CommandProcessor commandProcessor = CommandProcessor.getInstance();
        commandProcessor.markCurrentCommandAsGlobal(project);
        commandProcessor.allowMergeGlobalCommands(() -> {
            HaxeCreateTypeDialogBuilder builder = HaxeIntroduceTypeUtil.createTypeDialog(project, myPsiTargetPointer);
            HaxeFileTemplateUtil.addTemplateKinds(HaxeFileTemplateUtil.getApplicableTemplates(project), builder::addKind);
            builder.setDefaultText(createDefaultNewFileQname());
            builder.show(HaxeBundle.message("haxe.quickfix.create.type.failed"), CLASS_TEMPLATE, this::updateElement);
        });
    }

    private void updateElement(PsiElement created, String qname) {
        HaxeIntroduceTypeUtil.updateElement(myPsiTargetPointer, qname);
    }

    /** {@code pack.TypeName}: the identifier as a new module of its own package. */
    private String createDefaultNewFileQname() {
        String typeName = myPsiTargetPointer.getElement().getText();
        if (myPsiTargetPointer.getContainingFile() instanceof HaxeFile haxeFile) {
            return haxeFile.getModel().getPackageName() + "." + typeName;
        }
        return typeName;
    }
}
