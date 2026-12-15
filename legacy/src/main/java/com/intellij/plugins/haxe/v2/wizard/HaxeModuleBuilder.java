package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.ide.util.projectWizard.ModuleBuilder;
import com.intellij.openapi.module.GeneralModuleType;
import com.intellij.openapi.module.ModuleType;
import consulo.configurable.ConfigurationException;
import consulo.content.bundle.Sdk;
import consulo.module.content.layer.ContentEntry;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeWizardBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;

import java.io.IOException;

/**
 * Creates plain {@link GeneralModuleType} modules for Haxe (v2). The custom
 * HAXE_MODULE type is legacy: Haxe-ness comes from the build files in the module,
 * not from the module type.
 */
public final class HaxeModuleBuilder extends ModuleBuilder {

  public static final String SOURCE_DIR = "src";

  @Override
  public ModuleType<?> getModuleType() {
    return GeneralModuleType.INSTANCE;
  }

  @Override
  public void setupRootModel(ModifiableRootModel model) throws ConfigurationException {
    String contentEntryPath = getContentEntryPath();
    if (contentEntryPath == null) return;

    VirtualFile contentRoot = createContentRoot(contentEntryPath);
    ContentEntry contentEntry = model.addContentEntry(contentRoot);
    contentEntry.addSourceFolder(contentRoot.getUrl() + "/" + SOURCE_DIR, false);
    assignSdk(model);
  }

  private static VirtualFile createContentRoot(String contentEntryPath) throws ConfigurationException {
    try {
      VirtualFile contentRoot = VfsUtil.createDirectoryIfMissing(contentEntryPath);
      if (contentRoot == null) {
        throw new ConfigurationException(HaxeWizardBundle.message("haxe.wizard.cannot.create.content.root", contentEntryPath));
      }
      VfsUtil.createDirectoryIfMissing(contentRoot, SOURCE_DIR);
      return contentRoot;
    }
    catch (IOException e) {
      throw new ConfigurationException(HaxeWizardBundle.message("haxe.wizard.cannot.create.content.root", contentEntryPath));
    }
  }

  /**
   * The module gets the SDK v2 resolves it against anyway - the Build Tools
   * default (HaxeProjectSdkStep writes it before commit), else the first
   * registered Haxe SDK - as an explicit module SDK, so the editor has it
   * before the next project open applies the effective SDKs.
   */
  static void assignSdk(ModifiableRootModel model) {
    Sdk sdk = HaxeToolPathResolver.findConfiguredSdk(model.getProject());
    if (sdk == null) {
      model.inheritSdk();
    }
    else {
      model.setSdk(sdk);
    }
  }
}
