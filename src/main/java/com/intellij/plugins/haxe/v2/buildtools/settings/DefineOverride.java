package com.intellij.plugins.haxe.v2.buildtools.settings;


/** One IDE define entry of a build file: set on top of the build's own defines, or removing one of them (see {@link HaxeIdeOverridesStore}). */
public record DefineOverride(String name, String value, DefineEffect effect) {
}
