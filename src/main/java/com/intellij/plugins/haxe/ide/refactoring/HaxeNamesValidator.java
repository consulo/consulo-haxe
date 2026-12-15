package com.intellij.plugins.haxe.ide.refactoring;

import consulo.language.editor.refactoring.NamesValidator;
import consulo.project.Project;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import consulo.language.ast.IElementType;

import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;

/** Decides what is a valid Haxe name. The platform asks before accepting a rename, the name suggesters before offering a name. */
@ExtensionImpl
public class HaxeNamesValidator implements NamesValidator {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HaxeLanguage.INSTANCE;
  }

  // an identifier as the compiler lexes it: an ASCII letter or underscore, then ASCII letters, digits and underscores
  private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
  /** The reserved words and the constant keywords; the soft keywords ({@code to}, {@code from}) remain usable as names. */
  private static final Set<String> KEYWORDS = keywords();

  public static boolean isIdentifier(String name) {
    return IDENTIFIER.matcher(name).matches() && !isKeyword(name);
  }

  public static boolean isKeyword(String name) {
    return KEYWORDS.contains(name);
  }

  @Override
  public boolean isKeyword(String name, Project project) {
    return isKeyword(name);
  }

  @Override
  public boolean isIdentifier(String name, Project project) {
    return isIdentifier(name);
  }

  private static Set<String> keywords() {
    IElementType[] reserved = HaxeTokenTypeSets.KEYWORDS.getTypes();
    IElementType[] constants = HaxeTokenTypeSets.KEYWORD_CONSTANTS.getTypes();
    return Stream.concat(Arrays.stream(reserved), Arrays.stream(constants))
      .map(IElementType::toString)
      .collect(Collectors.toSet());
  }
}
