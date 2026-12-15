import org.jspecify.annotations.NullMarked;

/**
 * GLSL injection for OpenFL shaders - loaded only when the Shader plugin is installed.
 */
@NullMarked
module com.intellij.plugins.haxe.shader {
    requires com.intellij.plugins.haxe;
    requires consulo.shader.glsl.api;

    opens com.intellij.plugins.haxe.shader to consulo.component.impl;
}
