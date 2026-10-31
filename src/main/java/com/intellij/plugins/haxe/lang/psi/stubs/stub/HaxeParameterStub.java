package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.psi.HaxeParameter;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubBase;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import org.jspecify.annotations.Nullable;

/**
 * Stub for parameter declarations (parameter, restParameter, untypedParameter).
 */
public class HaxeParameterStub extends StubBase<HaxeParameter> implements StubWithName {
  private static final int IS_OPTIONAL = 0b001;
  private static final int IS_REST     = 0b010;
  private static final int HAS_INIT    = 0b100;

  private final String name;
  private final int flags;

  public HaxeParameterStub(StubElement<?> parent, IElementType elementType,
                            @Nullable String name, boolean isOptional, boolean isRest, boolean hasInit) {
    super(parent, (IStubElementType) elementType);
    this.name = name;
    this.flags =
            (isOptional ? IS_OPTIONAL : 0)
            | (isRest ? IS_REST : 0)
            | (hasInit ? HAS_INIT : 0);
  }

  public HaxeParameterStub(StubElement<?> parent, IElementType elementType,
                            @Nullable String name, int flags) {
    super(parent, (IStubElementType) elementType);
    this.name = name;
    this.flags = flags;
  }

  @Override
  @Nullable
  public String getName() {
    return name;
  }

  public int getFlags() {
    return flags;
  }

  public boolean isOptional() {
    return (flags & IS_OPTIONAL) != 0;
  }

  public boolean isRest() {
    return (flags & IS_REST) != 0;
  }

    public boolean hasInit() {
      return (flags & HAS_INIT) != 0;
    }
}
