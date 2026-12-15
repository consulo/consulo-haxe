package com.intellij.plugins.haxe.v2.testing.run;

import consulo.execution.lineMarker.RunLineMarkerContributor;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.annotation.component.ExtensionImpl;
import consulo.execution.debug.icon.ExecutionDebugIconGroup;
import consulo.execution.icon.ExecutionIconGroup;
import consulo.language.Language;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.ex.action.AnActionWithSyncUpdate;
import consulo.ui.image.Image;
import consulo.ui.ex.action.AnAction;
import consulo.ui.ex.action.AnActionEvent;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeComponentName;
import com.intellij.plugins.haxe.lang.psi.HaxeIdentifier;
import com.intellij.plugins.haxe.lang.psi.HaxeMethod;
import com.intellij.plugins.haxe.v2.testing.HaxeTestClasses;
import com.intellij.plugins.haxe.v2.testing.HaxeTestContext;
import consulo.language.psi.PsiElement;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.language.psi.util.PsiTreeUtil;
import org.jspecify.annotations.Nullable;

/**
 * Run/Debug gutter markers on test classes and methods. A marker appears only
 * when a marked-or-conventional tests build owns the file (see
 * {@link HaxeTestContext}) and that build's framework recognizes the element -
 * class markers run the suite through the framework's single-suite template,
 * method markers the one test (frameworks without a method mechanism show
 * class markers only).
 */
@ExtensionImpl
public final class HaxeTestRunLineMarkerContributor extends RunLineMarkerContributor {

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public @Nullable Info getInfo(PsiElement element) {
    if (element.getFirstChild() != null) return null; // leaves only, per the contributor contract
    PsiElement identifier = element.getParent();
    if (!(identifier instanceof HaxeIdentifier)) return null;
    PsiElement componentName = identifier.getParent();
    if (!(componentName instanceof HaxeComponentName)) return null;

    PsiElement owner = componentName.getParent();
    if (owner instanceof HaxeClass haxeClass) {
      return classInfo(element, haxeClass);
    }
    if (owner instanceof HaxeMethod method) {
      return methodInfo(element, method);
    }
    return null;
  }

  @Nullable
  private static Info classInfo(PsiElement element, HaxeClass haxeClass) {
    HaxeTestContext context = HaxeTestContext.forFile(element.getContainingFile());
    if (context == null || !context.framework().isTestClass(haxeClass)) return null;
    String reference = HaxeTestClasses.templateReference(haxeClass);
    if (reference == null) return null;
    return info(context, reference, null, haxeClass.getName(), ExecutionIconGroup.gutterRun());
  }

  @Nullable
  private static Info methodInfo(PsiElement element, HaxeMethod method) {
    HaxeTestContext context = HaxeTestContext.forFile(element.getContainingFile());
    if (context == null || context.framework().singleRunTemplate(true) == null) return null;
    HaxeClass enclosing = PsiTreeUtil.getParentOfType(method, HaxeClass.class);
    if (enclosing == null) return null;
    if (!context.framework().isTestClass(enclosing) || !context.framework().isTestMethod(method)) return null;
    String reference = HaxeTestClasses.templateReference(enclosing);
    if (reference == null) return null;
    String presentable = enclosing.getName() + "." + method.getName();
    return info(context, reference, method.getName(), presentable, ExecutionIconGroup.gutterRun());
  }

  private static Info info(HaxeTestContext context,
                           String testClass,
                           @Nullable String testMethod,
                           @Nullable String presentable,
                           Image icon) {
    String shown = presentable != null ? presentable : testClass;
    AnAction[] actions = {
      new SingleRunAction(false, context.testsBuildPath(), testClass, testMethod, shown),
      new SingleRunAction(true, context.testsBuildPath(), testClass, testMethod, shown)
    };
    return new Info(icon, ignored -> HaxeBundle.message("haxe.test.gutter.tooltip", shown), actions);
  }

  /** One gutter popup entry: runs (or debugs) the selected suite/test through the tests build's configuration. */
  private static final class SingleRunAction extends AnAction implements AnActionWithSyncUpdate {
    private final boolean debug;
    private final String buildFilePath;
    private final String testClass;
    private final @Nullable String testMethod;

    SingleRunAction(boolean debug,
                    String buildFilePath,
                    String testClass,
                    @Nullable String testMethod,
                    String presentable) {
      super(HaxeBundle.messageValue(debug ? "haxe.test.gutter.debug" : "haxe.test.gutter.run", presentable),
            LocalizeValue.empty(),
            debug ? ExecutionDebugIconGroup.actionStartdebugger() : PlatformIconGroup.actionsExecute());
      this.debug = debug;
      this.buildFilePath = buildFilePath;
      this.testClass = testClass;
      this.testMethod = testMethod;
    }

    @RequiredUIAccess
    @Override
    public void actionPerformed(AnActionEvent e) {
      Project project = e.getData(Project.KEY);
      if (project == null) return;
      if (debug) {
        HaxeTestRunConfigurations.debugSingle(project, buildFilePath, testClass, testMethod);
      }
      else {
        HaxeTestRunConfigurations.runSingle(project, buildFilePath, testClass, testMethod);
      }
    }

    @RequiredUIAccess
    @Override
    public void update(AnActionEvent e) {
      Project project = e.getData(Project.KEY);
      boolean available = project != null
        && (!debug || HaxeTestRunConfigurations.isDebugSupported(project, buildFilePath));
      e.getPresentation().setEnabled(available);
    }

  }
}
