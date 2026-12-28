package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.logging.Logger;
import consulo.component.persist.scheme.SchemeImportException;
import consulo.component.persist.scheme.SchemeImporter;
import consulo.haxe.localize.HaxeCodeStyleBundleLocalize;
import consulo.language.codeStyle.CodeStyleScheme;
import org.jspecify.annotations.Nullable;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.List;
import consulo.annotation.component.ExtensionImpl;
import java.io.InputStream;

/**
 * Imports a haxe-formatter (HaxeCheckstyle) hxformat.json as a code style
 * scheme: the hxformat DEFAULTS first, then the file's overrides. Config keys
 * that cannot be honored are listed in the post-import message.
 */
@ExtensionImpl
public class HxformatSchemeImporter implements SchemeImporter<CodeStyleScheme> {

  private static final Logger LOG = Logger.getInstance(HxformatSchemeImporter.class);
  private static final int REPORTED_KEYS_LIMIT = 10;

  // the extension is a singleton: this carries the LAST import's result from
  // importScheme to the immediately following getAdditionalImportInfo call
  private List<String> lastUnsupported = List.of();

  // Consulo: SchemeImporter reads from a stream into a scheme the platform created
  @Override
  public Class<CodeStyleScheme> getSchemeClass() {
    return CodeStyleScheme.class;
  }

  @Override
  public String getName() {
    return "hxformat.json (haxe-formatter)";
  }

  @Override
  public String getSourceExtension() {
    return "json";
  }

  @Override
  public String[] readSchemeNames(InputStream inputStream) {
    return new String[]{"hxformat"};
  }

  @Override
  public void importScheme(InputStream inputStream, @Nullable String sourceScheme, CodeStyleScheme scheme) throws SchemeImportException {
    lastUnsupported = List.of();
    JsonNode root = readJson(inputStream);
    HxformatDefaultProfile.apply(scheme.getCodeStyleSettings());
    lastUnsupported = HxformatJsonMapper.apply(scheme.getCodeStyleSettings(), root);
    // the post-import balloon is short-lived - the log keeps the full list
    for (String key : lastUnsupported) {
      LOG.warn("hxformat.json import: unsupported setting " + key);
    }
  }

  public @Nullable String getAdditionalImportInfo(CodeStyleScheme scheme) {
    if (lastUnsupported.isEmpty()) {
      return HaxeCodeStyleBundleLocalize.hxformatImportComplete().get();
    }
    List<String> shown = lastUnsupported.subList(0, Math.min(REPORTED_KEYS_LIMIT, lastUnsupported.size()));
    String keys = String.join(", ", shown);
    if (lastUnsupported.size() > shown.size()) {
      keys += ", …";
    }
    return HaxeCodeStyleBundleLocalize.hxformatImportPartial(lastUnsupported.size(), keys).get();
  }

  private static JsonNode readJson(InputStream inputStream) throws SchemeImportException {
    try {
      return HxformatConfigs.readJsonTree(inputStream);
    }
    catch (IOException | JacksonException e) {
      throw new SchemeImportException(HaxeCodeStyleBundleLocalize.hxformatImportParseError(e.getMessage()).get());
    }
  }
}
