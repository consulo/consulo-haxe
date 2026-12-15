package com.intellij.plugins.haxe.haxelib.definitions.tags;

import lombok.EqualsAndHashCode;
import lombok.Value;
import org.jspecify.annotations.Nullable;

@Value
@EqualsAndHashCode(callSuper = true)
public class ProjectXmlDefineValue extends ProjectXmlConditionalValue {
  String name;

  public ProjectXmlDefineValue(String name, @Nullable String ifCondition, @Nullable String unlessCondition) {
    super(ifCondition, unlessCondition);
    this.name = name;
  }
}
