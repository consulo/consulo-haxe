package com.intellij.plugins.haxe.ide.actions.editor.copypaste;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.editor.HaxeRestoreReferencesDialog;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.application.Application;
import consulo.codeEditor.Editor;
import consulo.document.Document;
import consulo.document.RangeMarker;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.haxe.java.psi.PsiClass;
import consulo.ide.impl.idea.codeInsight.editorActions.CopyPastePostProcessor;
import consulo.language.editor.CodeInsightSettings;
import consulo.language.editor.WriteCommandAction;
import consulo.language.editor.hint.HintManager;
import consulo.language.editor.util.CollectHighlightsUtil;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiManager;
import consulo.language.psi.PsiUtilCore;
import consulo.localize.LocalizeValue;
import consulo.project.DumbService;
import consulo.project.Project;
import consulo.ui.ModalityState;
import consulo.util.collection.ArrayUtil;
import consulo.util.lang.Comparing;
import consulo.util.lang.ref.SimpleReference;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.*;

/**
 *  Mostly a Copy of jetbrains com.intellij.codeInsight.editorActions.CopyPasteReferenceProcessor but with Haxe specific types
 */

@CustomLog
public abstract class HaxeBaseCopyPasteReferenceProcessor <TRef extends PsiElement>
        extends CopyPastePostProcessor<HaxeReferenceTransferableData> {
    // Consulo: IntelliJ's ReferenceCopyPasteProcessor marker interface does not exist (consulo-java's CopyPasteReferenceProcessor has none either)

    @Override
    public List<HaxeReferenceTransferableData> collectTransferableData(PsiFile file, Editor editor, int [] startOffsets, int [] endOffsets) {
        if (CodeInsightSettings.getInstance().ADD_IMPORTS_ON_PASTE == CodeInsightSettings.NO) {
            return Collections.emptyList();
        }

        if (!(file instanceof HaxeFile)) {
            return Collections.emptyList();
        }

        ArrayList<HaxeReferenceData> array = new ArrayList<>();
        int refOffset = 0; // this is an offset delta for conversion from absolute offset to an offset inside clipboard contents
        for (int j = 0; j < startOffsets.length; j++) {
            refOffset += startOffsets[j];
            List<PsiElement> elements = CollectHighlightsUtil.getElementsInRange(file, startOffsets[j], endOffsets[j]);
            addReferenceData(file, refOffset, elements, array);
            refOffset -= endOffsets[j] + 1; // 1 accounts for line break inserted between contents corresponding to different carets
        }

        if (array.isEmpty()) {
            return Collections.emptyList();
        }

        return Collections.singletonList(new HaxeReferenceTransferableData(array.toArray(new HaxeReferenceData[0])));
    }

    /** Records the import-relevant references among one copied range's elements; called once per caret range. */
    protected abstract void addReferenceData(PsiFile file, int startOffset, List<PsiElement> elements,
                                             ArrayList<HaxeReferenceData> to);

    @Override
    public List<HaxeReferenceTransferableData> extractTransferableData(Transferable content) {
        HaxeReferenceTransferableData referenceData = null;
        if (CodeInsightSettings.getInstance().ADD_IMPORTS_ON_PASTE != CodeInsightSettings.NO) {
            try {
                DataFlavor flavor = HaxeReferenceData.getDataFlavor();
                if (flavor != null) {
                    referenceData = (HaxeReferenceTransferableData)content.getTransferData(flavor);
                }
            }
            catch (UnsupportedFlavorException | IOException ignored) {
            }
        }

        if (referenceData != null) { // copy to prevent changing of original by convertLineSeparators
            return Collections.singletonList(referenceData.clone());
        }

        return Collections.emptyList();
    }

    @Override
    public void processTransferableData(Project project,
                                        Editor editor,
                                        RangeMarker bounds,
                                        int caretOffset,
                                        SimpleReference<Boolean> indented, List<HaxeReferenceTransferableData> values) {
        if (DumbService.getInstance(project).isDumb()) {
            return;
        }
        Document document = editor.getDocument();
        PsiFile file = PsiDocumentManager.getInstance(project).getPsiFile(document);

        if (!(file instanceof HaxeFile)) {
            return;
        }

        PsiDocumentManager.getInstance(project).commitAllDocuments();
        assert values.size() == 1;
        HaxeReferenceData[] referenceData = values.getFirst().getData();
        TRef[] refs = findReferencesToRestore(file, bounds, referenceData);
        if (CodeInsightSettings.getInstance().ADD_IMPORTS_ON_PASTE == CodeInsightSettings.ASK) {
            askReferencesToRestore(project, refs, referenceData);
        }
        PsiDocumentManager.getInstance(project).commitAllDocuments();
        // Consulo: ApplicationEx.runWriteActionWithCancellableProgressInDispatchThread is internal API;
        // a plain write action, as consulo-java's CopyPasteReferenceProcessor does
        Set<String> imported = new TreeSet<>();
        Application app = Application.get();
        app.runWriteAction(() -> restoreReferences(referenceData, refs, imported));
        if (CodeInsightSettings.getInstance().ADD_IMPORTS_ON_PASTE == CodeInsightSettings.YES && !imported.isEmpty()) {
            LocalizeValue notificationText = HaxeBundle.messageValue("copy.paste.reference.notification", imported.size());
            app.invokeLater(
                    () -> showHint(editor, notificationText, e -> {
                        if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
                            reviewImports(project, file, imported);
                        }
                    }), ModalityState.nonModal(), editor::isDisposed);
        }
    }

    protected abstract void removeImports(PsiFile file, Set<String> imports);

    private void reviewImports(Project project, PsiFile file, Set<String> importedClasses) {
        HaxeRestoreReferencesDialog dialog = new HaxeRestoreReferencesDialog(project, importedClasses.toArray(String[]::new));
        dialog.setTitle(HaxeBundle.messageValue("dialog.import.on.paste.title3"));
        if (dialog.showAndGet()) {
            List<String> selectedElements = dialog.getSelectedElements();
            if (!selectedElements.isEmpty()) {
                WriteCommandAction.runWriteCommandAction(project, "", null, () ->
                        removeImports(file, new HashSet<>(selectedElements)));
            }
        }
    }



    protected abstract TRef [] findReferencesToRestore(PsiFile file,
                                                                RangeMarker bounds,
                                                                HaxeReferenceData [] referenceData);


    protected abstract void restoreReferences(HaxeReferenceData [] referenceData,
                                              TRef [] refs,
                                              Set<? super String> imported);

    private static void askReferencesToRestore(Project project, PsiElement [] refs,
                                               HaxeReferenceData [] referenceData) {
        PsiManager manager = PsiManager.getInstance(project);

        ArrayList<Object> array = new ArrayList<>();
        Object[] refObjects = new Object[refs.length];
        for (int i = 0; i < referenceData.length; i++) {
            PsiElement ref = refs[i];
            if (ref != null) {
                log.assertTrue(ref.isValid());
                HaxeReferenceData data = referenceData[i];
                // Consulo: our JavaPsiFacade shim has no findClass(); look the class up in the Haxe FQN index instead
                PsiClass refClass = HaxeResolveUtil.findClassByQName(data.qClassName, manager, ref.getResolveScope());
                if (refClass == null) continue;

                Object refObject = refClass;
                if (data.staticMemberName != null) {
                    //Show static members as Strings
                    refObject = refClass.getQualifiedName() + "." + data.staticMemberName;
                }
                refObjects[i] = refObject;

                if (!array.contains(refObject)) {
                    array.add(refObject);
                }
            }
        }
        if (array.isEmpty()) return;

        Object[] selectedObjects = ArrayUtil.toObjectArray(array);
        Arrays.sort(selectedObjects, (o1, o2) -> getFQName(o1).compareToIgnoreCase(getFQName(o2)));
        String[] strings = Arrays.stream(selectedObjects).map(Object::toString).toArray(String[]::new);
        HaxeRestoreReferencesDialog dialog = new HaxeRestoreReferencesDialog(project, strings);
        dialog.show();
        selectedObjects = dialog.getSelectedElements().toArray();

        for (int i = 0; i < referenceData.length; i++) {
            PsiElement ref = refs[i];
            if (ref != null) {
                PsiUtilCore.ensureValid(ref);
                Object refObject = refObjects[i];
                boolean found = false;
                for (Object selected : selectedObjects) {
                    if (Comparing.equal(refObject, selected)) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    refs[i] = null;
                }
            }
        }
    }

    private static void showHint(Editor editor, LocalizeValue info, @Nullable HyperlinkListener hyperlinkListener) {
        if (Application.get().isUnitTestMode()) return;
        // Consulo: HintManagerImpl/LightweightHint internals replaced by the public HintManager API
        HintManager.getInstance().showInformationHint(editor, info, hyperlinkListener);
    }

    private static String getFQName(Object element) {
        return element instanceof PsiClass ? ((PsiClass)element).getQualifiedName() : (String)element;
    }
}