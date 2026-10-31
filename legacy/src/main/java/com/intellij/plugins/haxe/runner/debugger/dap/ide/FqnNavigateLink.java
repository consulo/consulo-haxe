package com.intellij.plugins.haxe.runner.debugger.dap.ide;

import consulo.ui.ModalityState;
import consulo.application.ReadAction;
import consulo.component.ProcessCanceledException;
import consulo.application.progress.ProgressIndicator;
import consulo.application.progress.Task;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeNamedComponent;
import com.intellij.plugins.haxe.lang.psi.impl.HaxeReferenceUtil;
import com.intellij.plugins.haxe.util.HaxeQnameResolveUtil;
import com.intellij.plugins.haxe.util.HaxeReadActions;
import consulo.navigation.Navigatable;
import consulo.language.psi.PsiElement;
import consulo.ui.ex.OpenSourceUtil;
import consulo.application.util.concurrent.AppExecutorUtil;
import consulo.execution.debug.frame.XFullValueEvaluator;
import consulo.execution.debug.frame.XValueNode;
import org.jspecify.annotations.Nullable;

/** Turns a debugger value naming a class or member into a "Navigate" link on its tree node. */
final class FqnNavigateLink {

  static void attach(XValueNode node, Project project, String value) {
    String possibleQname = stripFunctionPrefix(value);
    if (HaxeReferenceUtil.textCanBeQname(possibleQname)) {
      new Task.Backgroundable(project, HaxeDebuggerBundle.message("dap.debugger.value.navigate.resolving"), true) {
        @Override
        public void run(ProgressIndicator indicator) {
          PsiElement element = resolve(project, possibleQname);
          if (element instanceof HaxeNamedComponent component) {
            // getName() reads the stub tree - back under the read lock, the
            // resolve() above releases it before returning
            String componentName = HaxeReadActions.compute(component::getName);
            String message = HaxeDebuggerBundle.message("dap.debugger.value.navigate.link");
            String tooltip = HaxeDebuggerBundle.message("dap.debugger.value.navigate.tooltip", componentName);
            node.setFullValueEvaluator(new NavigatableValue(message, tooltip, possibleQname, project).setShowValuePopup(false));
          }
        }
      }.queue();
    }
  }

  private static @Nullable PsiElement resolve(Project project, String value) {
    try {
      return ReadAction.computeCancellable(() -> HaxeQnameResolveUtil.findClassOrMember(value, project));
    }
    catch (ProcessCanceledException e) {
      throw e;
    }
    catch (Exception e) {
      return null;
    }
  }

  private static String stripFunctionPrefix(String componentName) {
    if (componentName == null) return "<unknown>";
    return componentName.startsWith("function ") ? componentName.substring("function ".length()) : componentName;
  }

  private static class NavigatableValue extends XFullValueEvaluator {
    private final Project myProject;
    private final String myValue;

    public NavigatableValue(String message, String tooltip, String value, Project project) {
      super(message, new LinkAttributes(tooltip, null, null));
      myProject = project;
      myValue = value;
    }

    @Override
    public void startEvaluation(XFullValueEvaluationCallback callback) {
      ReadAction.nonBlocking(this::getNavigatable)
        // opening an editor changes the model, which the platform refuses under any() modality
        .finishOnUiThread(ModalityState.nonModal(), this::performNavigation)
        .submit(AppExecutorUtil.getAppExecutorService());

      callback.evaluated("");
    }

    private void performNavigation(Navigatable navigatable) {
      if (navigatable != null && navigatable.canNavigate()) {
        OpenSourceUtil.navigate(true, navigatable);
      }
    }

    private @Nullable Navigatable getNavigatable() {
      if (resolve(myProject, myValue) instanceof Navigatable navigatable) {
        return navigatable;
      }
      return null;
    }
  }
}
