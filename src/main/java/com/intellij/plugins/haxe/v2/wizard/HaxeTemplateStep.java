package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkType;
import consulo.content.bundle.Sdk;
import consulo.content.bundle.SdkTable;
import consulo.disposer.Disposable;
import consulo.module.creation.ui.UnifiedProjectOrModuleNameStep;
import consulo.module.ui.BundleBox;
import consulo.module.ui.BundleBoxBuilder;
import consulo.ui.ComboBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

/**
 * Name and location, the Haxe SDK, the template's own fields and the
 * haxelib repository choice (it applies to every template).
 * <p>
 * Consulo: upstream's separate SDK step and template switcher are one step
 * here - the template is chosen in the wizard's tree.
 */
public class HaxeTemplateStep extends UnifiedProjectOrModuleNameStep<HaxeNewModuleContext> {
  private final HaxeTemplateForm myForm;
  private @Nullable BundleBox myBundleBox;
  private @Nullable ComboBox<Boolean> myRepositoryBox;

  public HaxeTemplateStep(HaxeNewModuleContext context) {
    super(context);
    myForm = context.getForm();
  }

  @RequiredUIAccess
  @Override
  protected void extend(FormBuilder builder, Disposable uiDisposable) {
    super.extend(builder, uiDisposable);

    BundleBox bundleBox = BundleBoxBuilder.create(uiDisposable).withSdkTypeFilter(sdkTypeId -> sdkTypeId instanceof HaxeSdkType).build();
    bindBundleBox(bundleBox);
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.sdk.label"), bundleBox.getComponent());
    ComboBox<BundleBox.BundleBoxItem> component = bundleBox.getComponent();
    if (component.getDataModel().getSize() > 0) {
      component.setValueByIndex(0);
    }
    myBundleBox = bundleBox;

    myForm.extend(builder);

    // local = create a project .haxelib
    ComboBox<Boolean> repositoryBox = ComboBox.<Boolean>builder()
      .add(Boolean.FALSE, HaxeWizardBundle.messageValue("haxe.wizard.haxelib.repo.global"))
      .add(Boolean.TRUE, HaxeWizardBundle.messageValue("haxe.wizard.haxelib.repo.local"))
      .build();
    repositoryBox.setValue(Boolean.FALSE);
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.haxelib.repo.label"), repositoryBox);
    myRepositoryBox = repositoryBox;
  }

  @Override
  public void onStepLeave(HaxeNewModuleContext context) {
    super.onStepLeave(context);

    BundleBox bundleBox = myBundleBox;
    String selectedBundleName = bundleBox != null ? bundleBox.getSelectedBundleName() : null;
    Sdk sdk = selectedBundleName != null ? SdkTable.getInstance().findSdk(selectedBundleName) : null;
    context.setSdk(sdk);

    ComboBox<Boolean> repositoryBox = myRepositoryBox;
    context.setLocalHaxelibRepository(repositoryBox != null && Boolean.TRUE.equals(repositoryBox.getValue()));

    myForm.onStepLeave();
  }
}
