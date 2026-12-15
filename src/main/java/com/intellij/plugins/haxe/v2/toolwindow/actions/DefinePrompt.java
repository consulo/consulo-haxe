package com.intellij.plugins.haxe.v2.toolwindow.actions;

import consulo.project.Project;
import consulo.ui.ex.InputValidatorEx;
import consulo.ui.ex.awt.Messages;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileInfo.HaxeDefine;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeDefineContextService;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * Shared input dialogs for environment define actions: "name or name=value"
 * for a SET entry, a bare name for a REMOVE entry.
 */
final class DefinePrompt {

  record DefineInput(String name, String value) {
  }

  /** Accepts "name" or "name=value" for a SET entry. */
  private static final InputValidatorEx DEFINE_INPUT = validator(DefinePrompt::defineInputError);

  /** Accepts a bare define name only; "name=value" belongs to Add Define. */
  private static final InputValidatorEx UNDEFINE_NAME = validator(DefinePrompt::undefineNameError);

  private DefinePrompt() {
  }

  /**
   * A validator accepting the input its error function has no error for.
   * Consulo: InputValidatorEx is not a functional interface (upstream: a method reference).
   */
  static InputValidatorEx validator(Function<String, @Nullable String> errorOf) {
    return new InputValidatorEx() {
      @Override
      public boolean checkInput(String inputString) {
        return errorOf.apply(inputString) == null;
      }

      @Override
      public @Nullable String getErrorText(String inputString) {
        return errorOf.apply(inputString);
      }
    };
  }

  @Nullable
  static DefineInput show(Project project, @Nullable String initialValue) {
    String input = Messages.showInputDialog(project,
                                            HaxeBundle.message("haxe.toolwindow.define.prompt"),
                                            HaxeBundle.message("haxe.toolwindow.define.title"),
                                            null,
                                            initialValue,
                                            DEFINE_INPUT);
    if (StringUtil.isEmptyOrSpaces(input)) return null;

    String[] parts = input.trim().split("=", 2);
    return new DefineInput(parts[0].trim(), parts.length > 1 ? parts[1].trim() : "");
  }

  /** The trimmed name of the define to hide with a REMOVE entry, or null when cancelled. */
  @Nullable
  static String showUndefineName(Project project) {
    String input = Messages.showInputDialog(project,
                                            HaxeBundle.message("haxe.toolwindow.add.undefine.message"),
                                            HaxeBundle.message("haxe.toolwindow.add.undefine.title"),
                                            null,
                                            null,
                                            UNDEFINE_NAME);
    return StringUtil.isEmptyOrSpaces(input) ? null : input.trim();
  }

  /** The error for a SET entry ("name" or "name=value"), or null when its name can be overridden. */
  @Nullable
  static String defineInputError(String entered) {
    return nameError(entered.split("=", 2)[0]);
  }

  /** The error for a REMOVE entry (a bare name), or null when it names a define that can be overridden. */
  @Nullable
  static String undefineNameError(String entered) {
    if (entered.contains("=")) return HaxeBundle.message("haxe.toolwindow.add.undefine.invalid");
    return nameError(entered);
  }

  /** A name is refused when it is not one, or when it identifies the compiler: an override cannot sensibly toggle {@code haxe_ver}. */
  @Nullable
  private static String nameError(String entered) {
    String name = entered.trim();
    if (!isDefineName(name)) return HaxeBundle.message("haxe.toolwindow.define.name.invalid");
    if (HaxeDefineContextService.isCompilerIdentityDefine(HaxeDefine.compilerName(name))) {
      return HaxeBundle.message("haxe.toolwindow.define.name.identity", name);
    }
    return null;
  }

  /** Whether the trimmed text is usable as a define name */
  private static boolean isDefineName(String name) {
    // any whitespace character inside the name
    return !name.isEmpty() && !name.matches(".*\\s.*");
  }
}
