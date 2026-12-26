package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeCodeStyleBundle;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyleSettings;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.language.psi.PsiFile;
import consulo.language.codeStyle.CodeStyle;
import consulo.language.codeStyle.CodeStyleFileLayer;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CodeStyleSettingsModifier;
import consulo.language.codeStyle.CodeStyleStatusBarUIContributor;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

import java.util.function.Consumer;
import consulo.language.codeStyle.CodeStyleSettingsModifier;
import consulo.annotation.component.ExtensionImpl;

/**
 * Formats a file by the project's OWN hxformat.json (haxe-formatter config)
 * when one exists, the way EditorConfig support overrides settings per file.
 * The nearest config above the file wins, matching the CLI's upward search.
 * The modifier applies the hxformat default profile and then the config's
 * keys onto a copy of the settings made for the file, so no scheme is created or changed. A scheme
 * opts out through {@link HaxeCodeStyleSettings#USE_PROJECT_HXFORMAT}.
 */
@ExtensionImpl
public class HxformatSettingsModifier implements CodeStyleSettingsModifier {

  @Override
  public void modifySettings(CodeStyleFileLayer layer, CodeStyleSettings settings, PsiFile file) {
    if (!(file instanceof HaxeFile)) return;
    if (!settings.getCustomSettings(HaxeCodeStyleSettings.class).USE_PROJECT_HXFORMAT) return;

    HxformatConfigs configs = HxformatConfigs.getInstance(file.getProject());
    layer.addDependency(configs.tracker());
    VirtualFile configFile = configFor(file);
    if (configFile == null) return;

    JsonNode root = configs.parsed(configFile);
    if (root == null) return;
    // disableFormatting turns the tool off for the folder; the closest IDE
    // equivalent is falling back to the plain scheme settings
    if (root.path("disableFormatting").asBoolean(false)) return;

    layer.changeSettings(fileSettings -> {
      HxformatDefaultProfile.apply(fileSettings);
      HxformatJsonMapper.apply(fileSettings, root);
    });
  }

  /** Decides the "may be overridden" note on the code style pages: only while a config can actually govern a file. */
  @Override
  public boolean mayOverrideSettingsOf(Project project) {
    boolean enabled = CodeStyle.getSettings(project).getCustomSettings(HaxeCodeStyleSettings.class).USE_PROJECT_HXFORMAT;
    return enabled && HxformatConfigs.getInstance(project).anyConfigAvailable();
  }

  /** Backs the note's Disable link; the platform applies it to the scheme and to the settings page's model. */
  @Override
  public @Nullable Consumer<CodeStyleSettings> getDisablingFunction() {
    return settings -> settings.getCustomSettings(HaxeCodeStyleSettings.class).USE_PROJECT_HXFORMAT = false;
  }

  @Override
  public LocalizeValue getName() {
    return HaxeCodeStyleBundle.messageValue("hxformat.modifier.name");
  }

  @Override
  public @Nullable CodeStyleStatusBarUIContributor getStatusBarUiContributor(CodeStyleFileLayer layer, PsiFile file) {
    VirtualFile configFile = configFor(file);
    return configFile == null ? null : new HxformatStatusBarContributor(configFile);
  }

  /** The hxformat.json governing the file (a copy resolves through its original), or null. */
  @Nullable
  private static VirtualFile configFor(PsiFile file) {
    VirtualFile virtualFile = file.getOriginalFile().getVirtualFile();
    return virtualFile == null ? null : HxformatConfigs.findConfig(file.getProject(), virtualFile);
  }
}
