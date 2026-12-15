package com.intellij.plugins.haxe.ide.hint.types;

import com.intellij.plugins.haxe.HaxeHintBundle;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.language.editor.inlay.DeclarativeInlayHintsProvider;
import consulo.language.editor.inlay.InlayGroup;
import consulo.localize.LocalizeValue;
import lombok.CustomLog;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Consulo: what upstream's plugin.xml declared for each {@code codeInsight.declarativeInlayProvider} - language,
 * provider id, name and description keys of the hint bundle, the TYPES group and the preview file
 * {@code inlayProviders/<id>/preview.hx} - is answered by the provider itself.
 */
@CustomLog
public abstract class HaxeTypeHintsProviderBase implements DeclarativeInlayHintsProvider {
  private final String myId;
  private final String myBundleKeyPrefix;

  protected HaxeTypeHintsProviderBase(String id, String bundleKeyPrefix) {
    myId = id;
    myBundleKeyPrefix = bundleKeyPrefix;
  }

  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  @Override
  public String getId() {
    return myId;
  }

  @Override
  public LocalizeValue getName() {
    return HaxeHintBundle.messageValue(myBundleKeyPrefix + ".name");
  }

  @Override
  public LocalizeValue getDescription() {
    return HaxeHintBundle.messageValue(myBundleKeyPrefix + ".description");
  }

  @Override
  public InlayGroup getGroup() {
    return InlayGroup.TYPES_GROUP;
  }

  @Override
  public LocalizeValue getPreviewFileText() {
    String path = "/inlayProviders/" + myId + "/preview.hx";
    try (InputStream stream = HaxeTypeHintsProviderBase.class.getResourceAsStream(path)) {
      if (stream == null) return LocalizeValue.empty();
      return LocalizeValue.of(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
    }
    catch (IOException e) {
      log.warn("Cannot read inlay preview " + path, e);
      return LocalizeValue.empty();
    }
  }
}
