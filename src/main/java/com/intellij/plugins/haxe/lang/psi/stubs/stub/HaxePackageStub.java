package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.HaxePackageStatement;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

/**
 * Stub for package statements.
 * Stores the fully qualified package name so it can be retrieved without parsing.
 */
public class HaxePackageStub extends StubBase<HaxePackageStatement> {

  private final String packageName;

  public HaxePackageStub(StubElement parent,
                         IElementType elementType,
                         @Nullable String packageName) {
    super(parent, (IStubElementType) elementType);
    this.packageName = packageName;
  }

  @Nullable
  public String getPackageName() {
    return packageName;
  }
}

