package com.intellij.plugins.haxe.v2.wizard;

import consulo.content.bundle.Sdk;
import consulo.module.creation.NewModuleWizardContextBase;
import org.jspecify.annotations.Nullable;

/**
 * The wizard state of one Haxe template: the chosen SDK, the haxelib
 * repository choice and the template's form.
 */
public class HaxeNewModuleContext extends NewModuleWizardContextBase {
  private final HaxeProjectTemplate myTemplate;
  private final HaxeTemplateForm myForm;
  private @Nullable Sdk mySdk;
  private boolean myLocalHaxelibRepository;

  public HaxeNewModuleContext(boolean isNewProject, HaxeProjectTemplate template) {
    super(isNewProject);
    myTemplate = template;
    myForm = template.createForm();
  }

  public HaxeProjectTemplate getTemplate() {
    return myTemplate;
  }

  public HaxeTemplateForm getForm() {
    return myForm;
  }

  /** The chosen Haxe SDK; null when none is registered or chosen. */
  public @Nullable Sdk getSdk() {
    return mySdk;
  }

  public void setSdk(@Nullable Sdk sdk) {
    mySdk = sdk;
  }

  /** Whether to create a project-local {@code .haxelib} repository. */
  public boolean isLocalHaxelibRepository() {
    return myLocalHaxelibRepository;
  }

  public void setLocalHaxelibRepository(boolean localHaxelibRepository) {
    myLocalHaxelibRepository = localHaxelibRepository;
  }
}
