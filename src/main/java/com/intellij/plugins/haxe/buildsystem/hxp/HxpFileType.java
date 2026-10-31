package com.intellij.plugins.haxe.buildsystem.hxp;

import icons.HaxeIcons;
import consulo.language.file.LanguageFileType;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import org.jspecify.annotations.NonNull;

import javax.swing.*;
import java.nio.charset.StandardCharsets;
import consulo.ui.image.Image;
import consulo.localize.LocalizeValue;

/**
 * HXP project scripts (lime/hxp build files). The content IS Haxe source (a
 * {@code Project} class evaluated by the hxp tool), so the file type binds to
 * the Haxe language — registered as SECONDARY so .hx stays the language's
 * primary type. A distinct type keeps its own icon and lets features treat
 * project scripts differently from regular sources where needed.
 */
public final class HxpFileType extends LanguageFileType {
  public static final HxpFileType INSTANCE = new HxpFileType();

  public static final String DEFAULT_EXTENSION = "hxp";

  private HxpFileType() {
    super(HaxeLanguage.INSTANCE, true);
  }

  @Override
  public LocalizeValue getName() {
    return LocalizeValue.of("HXP");
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeBundle.messageValue("hxp.file.type.description");
  }

  // LanguageFileType defaults to the LANGUAGE's display name ("Haxe"), which
  // collides with HaxeFileType - the platform requires unique display names
  @Override
  public LocalizeValue getDisplayName() {
    return HaxeBundle.messageValue("hxp.file.type.display.name");
  }

  @Override
  public String getDefaultExtension() {
    return DEFAULT_EXTENSION;
  }

  @Override
  public Image getIcon() {
    return HaxeIcons.LIME_LOGO;
  }

  @Override
  public String getCharset(VirtualFile file, byte @NonNull [] content) {
    return StandardCharsets.UTF_8.name();
  }
}
