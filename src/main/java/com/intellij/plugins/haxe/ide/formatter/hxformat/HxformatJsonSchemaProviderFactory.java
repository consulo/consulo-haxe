package com.intellij.plugins.haxe.ide.formatter.hxformat;

import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeCodeStyleBundle;
import com.intellij.plugins.haxe.v2.buildtools.HaxeToolConfigs;
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider;
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory;
import com.jetbrains.jsonSchema.extension.SchemaType;
import com.jetbrains.jsonSchema.impl.JsonSchemaVersion;
import org.jspecify.annotations.Nullable;

import java.util.List;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

/**
 * Completion and validation for hxformat.json (the haxe-formatter /
 * HaxeCheckstyle formatter config) from a bundled schema authored against
 * formatter 1.18.0's config typedefs.
 */
@ExtensionImpl
public class HxformatJsonSchemaProviderFactory implements JsonSchemaProviderFactory {

  private static final String SCHEMA_RESOURCE_PATH = "/schema/hxformat/schema.json";

  @Override
  public List<JsonSchemaFileProvider> getProviders(Project project) {
    return List.of(new HxformatSchemaProvider());
  }

  private static class HxformatSchemaProvider implements JsonSchemaFileProvider {
    @Override
    public boolean isAvailable(VirtualFile file) {
      return HaxeToolConfigs.FORMATTER_CONFIG_NAME.equals(file.getName());
    }

    @Override
    public LocalizeValue getName() {
      return HaxeCodeStyleBundle.messageValue("hxformat.schema.name");
    }

    @Override
    public @Nullable VirtualFile getSchemaFile() {
      return JsonSchemaProviderFactory.getResourceFile(HxformatJsonSchemaProviderFactory.class, SCHEMA_RESOURCE_PATH);
    }

    @Override
    public SchemaType getSchemaType() {
      return SchemaType.embeddedSchema;
    }

    @Override
    public JsonSchemaVersion getSchemaVersion() {
      return JsonSchemaVersion.SCHEMA_7;
    }
  }
}
