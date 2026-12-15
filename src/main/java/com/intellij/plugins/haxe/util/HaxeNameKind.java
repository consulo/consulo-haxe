package com.intellij.plugins.haxe.util;

import consulo.util.lang.StringUtil;
import consulo.application.util.matcher.NameUtil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The kind of declaration a suggested name is for; it decides how the suggestions are cased. */
public enum HaxeNameKind {
  /** A class, interface, enum, abstract or typedef: UpperCamelCase. */
  TYPE,
  /** An enum constructor or enum-abstract value: UpperCamelCase. */
  ENUM_VALUE,
  /** A method or function: lowerCamelCase. */
  METHOD,
  /** A local, parameter or field: lowerCamelCase. */
  VARIABLE,
  /** A static final or inline value: UPPER_SNAKE_CASE first, lowerCamelCase after, since Haxe code uses both. */
  CONSTANT;

  /**
   * The name and its shorter tails in this kind's casing, longest first:
   * {@code userAccountName} gives {@code userAccountName}, {@code accountName},
   * {@code name}, or {@code USER_ACCOUNT_NAME}, {@code ACCOUNT_NAME},
   * {@code NAME} for a constant.
   */
  public List<String> variantsOf(String rawName) {
    if (this == CONSTANT) return tailsOf(rawName, true);
    Set<String> variants = new LinkedHashSet<>();
    for (String tail : tailsOf(rawName, false)) {
      variants.add(this == TYPE || this == ENUM_VALUE ? StringUtil.capitalize(tail) : tail);
    }
    return new ArrayList<>(variants);
  }

  /** The other casing Haxe code uses for the kind: lowerCamelCase for a constant, nothing for the rest. */
  public List<String> alternateVariantsOf(String rawName) {
    return this == CONSTANT ? VARIABLE.variantsOf(rawName) : List.of();
  }

  /** The whole name, without its tails, in each casing this kind uses: what a rename offers for a name that breaks the convention. */
  public List<String> recased(String name) {
    List<String> recased = new ArrayList<>();
    recased.add(variantsOf(name).getFirst());
    List<String> alternate = alternateVariantsOf(name);
    if (!alternate.isEmpty()) recased.add(alternate.getFirst());
    return recased;
  }

  /** The name and its tails as the platform builds them, reversed from its shortest-first order so the whole name leads. */
  private static List<String> tailsOf(String rawName, boolean upperSnake) {
    List<String> tails = new ArrayList<>(NameUtil.getSuggestionsByName(rawName, "", "", upperSnake, false, false));
    return tails.reversed();
  }
}
