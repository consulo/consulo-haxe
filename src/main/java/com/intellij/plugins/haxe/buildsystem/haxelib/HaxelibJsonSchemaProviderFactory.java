package com.intellij.plugins.haxe.buildsystem.haxelib;

import consulo.project.Project;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeBundle;
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider;
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory;
import com.jetbrains.jsonSchema.extension.SchemaType;
import org.jspecify.annotations.Nullable;

import java.net.URL;
import java.util.List;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

@ExtensionImpl
public class HaxelibJsonSchemaProviderFactory implements JsonSchemaProviderFactory {


  @Override
  public List<JsonSchemaFileProvider> getProviders(Project project) {
    return List.of(new haxelibSchemaProvider());
  }

  private static class haxelibSchemaProvider implements JsonSchemaFileProvider {

    @Override
    public boolean isAvailable(VirtualFile file) {
      return file.getName().equalsIgnoreCase("haxelib.json");
    }

    @Override
    public LocalizeValue getName() {
      return HaxeBundle.messageValue("haxelib.project.file.name");
    }

    @Override
    public @Nullable VirtualFile getSchemaFile() {
      URL resource = HaxelibJsonSchemaProviderFactory.class.getResource("/schema/haxelib/schema.json");
      return VirtualFileUtil.findFileByURL(resource);
    }

    @Override
    public SchemaType getSchemaType() {
      return SchemaType.embeddedSchema;
    }
  }
}
