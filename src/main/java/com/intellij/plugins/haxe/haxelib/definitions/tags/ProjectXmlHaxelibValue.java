package com.intellij.plugins.haxe.haxelib.definitions.tags;

import lombok.EqualsAndHashCode;
import lombok.Value;
import org.jspecify.annotations.Nullable;

@Value
@EqualsAndHashCode(callSuper = true)
public class ProjectXmlHaxelibValue extends ProjectXmlConditionalValue {
  String name;
  String version;


  public ProjectXmlHaxelibValue(String name,
                                @Nullable String version,
                                @Nullable String ifCondition,
                                @Nullable String unlessCondition) {
    super(ifCondition, unlessCondition);
    this.name = name;
    this.version = version;
  }
}
