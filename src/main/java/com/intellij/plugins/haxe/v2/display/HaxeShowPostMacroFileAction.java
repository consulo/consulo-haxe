package com.intellij.plugins.haxe.v2.display;

import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.language.psi.util.EditSourceUtil;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import consulo.language.editor.CommonDataKeys;
import consulo.application.ReadAction;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.ide.annotator.semantics.AnnotatorUtil;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerDisplayService.DisplayContext;
import consulo.navigation.Navigatable;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.ui.ex.OpenSourceUtil;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ActionImpl;
import consulo.annotation.component.ActionParentRef;
import consulo.annotation.component.ActionRef;

/**
 * Opens the generated-code preview of the file under the caret or selection:
 * the module as the compiler sees it after its build macros ran. Offered for
 * a file whose classes a build macro reaches ({@code @:build} on the class
 * or {@code @:autoBuild} on a type it extends or implements); expression
 * macros leave no such mark and are not detected. The preview opens on the
 * class and member at the caret when there is one.
 */
@ActionImpl(id = "Haxe.ShowPostMacroFile", parents = @ActionParentRef(@ActionRef(id = "EditorPopupMenu")))
public final class HaxeShowPostMacroFileAction extends AnAction implements AnActionWithSyncUpdate {

  /** What one invocation previews: the element the target stands for, and where the preview opens. */
  private record Preview(PsiElement previewed, DisplayContext context, HaxeGeneratedPreviewSpot spot) {
  }


  @Override
  public void update(AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(previewableFile(e) != null);
  }

  @Override
  public void actionPerformed(AnActionEvent e) {
    Preview preview = ReadAction.compute(() -> previewAt(e));
    if (preview == null) return;
    PsiElement target = HaxeGeneratedPreviewTarget.createElement(preview.previewed(), preview.context(), preview.spot());
    Navigatable descriptor = EditSourceUtil.getDescriptor(target);
    if (descriptor != null) OpenSourceUtil.navigate(e.getData(Project.KEY), true, descriptor);
  }

  /** The Haxe source the event names when a build macro reaches it and the compiler can serve it; null otherwise. Read action. */
  @Nullable
  private static HaxeFile previewableFile(AnActionEvent e) {
    Project project = e.getData(Project.KEY);
    if (project == null || !(e.getData(CommonDataKeys.PSI_FILE) instanceof HaxeFile file)) return null;
    VirtualFile virtualFile = file.getVirtualFile();
    if (virtualFile == null || HaxeGeneratedCodePreview.isPreview(virtualFile)) return null;
    if (!reachesBuildMacro(file)) return null;
    return HaxeCompilerFeatureAvailability.isAvailable(project, virtualFile) ? file : null;
  }

  /** Whether a build macro rewrites a class of the file. */
  static boolean reachesBuildMacro(HaxeFile file) {
    for (HaxeClass haxeClass : file.getClassList()) {
      if (AnnotatorUtil.hasMacroForCodeGeneration(haxeClass.getModel())) return true;
    }
    return false;
  }

  /** The preview for the caret's class and member, else for the file's first class; null when there is nothing to preview. */
  @Nullable
  private static Preview previewAt(AnActionEvent e) {
    HaxeFile file = previewableFile(e);
    if (file == null) return null;
    VirtualFile virtualFile = file.getVirtualFile();
    DisplayContext context = HaxeCompilerDisplayService.getInstance(file.getProject()).contextFor(virtualFile);
    if (context == null) return null;
    Editor editor = e.getData(CommonDataKeys.EDITOR);
    PsiElement atCaret = editor == null ? null : file.findElementAt(editor.getCaretModel().getOffset());
    if (atCaret != null) {
      HaxeGeneratedPreviewSpot spot = HaxeGeneratedPreviewSpot.around(atCaret, null);
      HaxeNamedComponent member = HaxeGeneratedPreviewSpot.enclosingMember(atCaret);
      HaxeClass haxeClass = PsiTreeUtil.getParentOfType(atCaret, HaxeClass.class, false);
      if (spot != null) return new Preview(member != null ? member : haxeClass, context, spot);
    }
    if (file.getClassList().isEmpty()) return null;
    HaxeClass firstClass = file.getClassList().get(0);
    HaxeGeneratedPreviewSpot spot = HaxeGeneratedPreviewSpot.of(firstClass, null, null);
    return spot == null ? null : new Preview(firstClass, context, spot);
  }
}
