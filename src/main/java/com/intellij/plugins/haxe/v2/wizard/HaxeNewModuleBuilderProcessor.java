package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.v2.buildtools.HaxeToolPathResolver;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildToolSettings;
import consulo.annotation.access.RequiredReadAction;
import consulo.content.bundle.Sdk;
import consulo.haxe.module.extension.HaxeMutableModuleExtension;
import consulo.logging.Logger;
import consulo.module.content.layer.ContentEntry;
import consulo.module.content.layer.ModifiableRootModel;
import consulo.module.creation.scratch.NewModuleBuilderProcessor;
import consulo.project.Project;
import consulo.ui.ex.wizard.WizardStep;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Creates one {@link HaxeProjectTemplate}: a Haxe module (extension enabled,
 * SDK set) with its src root, the template's files and, when chosen, the
 * project-local haxelib repository.
 */
public class HaxeNewModuleBuilderProcessor implements NewModuleBuilderProcessor<HaxeNewModuleContext> {
  private static final Logger LOG = Logger.getInstance(HaxeNewModuleBuilderProcessor.class);

  private final HaxeProjectTemplate myTemplate;

  public HaxeNewModuleBuilderProcessor(HaxeProjectTemplate template) {
    myTemplate = template;
  }

  @Override
  public HaxeNewModuleContext createContext(boolean isNewProject) {
    return new HaxeNewModuleContext(isNewProject, myTemplate);
  }

  @Override
  public void buildSteps(Consumer<WizardStep<HaxeNewModuleContext>> consumer, HaxeNewModuleContext context) {
    consumer.accept(new HaxeTemplateStep(context));
  }

  @RequiredReadAction
  @Override
  public void process(HaxeNewModuleContext context, ContentEntry contentEntry, ModifiableRootModel modifiableRootModel) {
    Project project = modifiableRootModel.getProject();
    Sdk sdk = context.getSdk();
    installSdk(project, modifiableRootModel, sdk);

    VirtualFile contentRootFile = contentEntry.getFile();
    if (contentRootFile == null) {
      return;
    }
    Path contentRoot = contentRootFile.toNioPath();
    HaxeTemplateScaffold.addSourceRoot(contentEntry, contentRoot);
    if (context.isLocalHaxelibRepository()) {
      HaxeTemplateScaffold.createLocalHaxelibRepo(contentEntry, contentRoot);
    }

    String moduleName = modifiableRootModel.getModule().getName();
    HaxeTemplateForm.Output output = context.getForm().generate(project, moduleName);
    if (output == null) {
      return;
    }
    try {
      HaxeTemplateScaffold.writeFiles(contentRoot, output.files());
    }
    catch (IOException e) {
      LOG.error("Cannot create the Haxe project in " + contentRoot, e);
      return;
    }
    String buildFileName = output.buildFileName();
    if (buildFileName != null) {
      HaxeTemplateScaffold.registerBuildFile(project, moduleName, contentRoot.resolve(buildFileName), output.targetId());
    }
  }

  /**
   * Makes {@code sdk} the module's Haxe SDK and, for the project, the Build
   * Tools default - what the tool window, builds, haxelib and the compiler
   * level follow. Without a choice the Build Tools default is left alone
   * unless unset, then it follows the configured SDK.
   * <p>
   * Consulo: no Project SDK - the SDK is the Haxe module extension's.
   */
  @RequiredReadAction
  private static void installSdk(Project project, ModifiableRootModel modifiableRootModel, @Nullable Sdk sdk) {
    HaxeBuildToolSettings settings = HaxeBuildToolSettings.getInstance(project);
    Sdk moduleSdk = sdk;
    if (moduleSdk != null) {
      settings.setSdkName(moduleSdk.getName());
    }
    else {
      moduleSdk = HaxeToolPathResolver.findConfiguredSdk(project);
      if (moduleSdk != null && settings.getSdkName() == null) {
        settings.setSdkName(moduleSdk.getName());
      }
    }

    HaxeMutableModuleExtension extension = modifiableRootModel.getExtensionWithoutCheck(HaxeMutableModuleExtension.class);
    if (extension == null) {
      return;
    }
    extension.setEnabled(true);
    if (moduleSdk != null) {
      extension.getInheritableSdk().set(null, moduleSdk);
      modifiableRootModel.addModuleExtensionSdkEntry(extension);
    }
  }
}
