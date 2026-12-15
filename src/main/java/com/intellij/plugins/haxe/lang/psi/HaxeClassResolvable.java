package com.intellij.plugins.haxe.lang.psi;


public interface HaxeClassResolvable extends  HaxeExpression  {
  // TODO mlo: rename to ResolveType or something like that
  HaxeResolveResult resolveHaxeClass();


}
