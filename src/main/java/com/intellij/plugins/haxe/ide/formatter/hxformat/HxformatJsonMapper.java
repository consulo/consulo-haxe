package com.intellij.plugins.haxe.ide.formatter.hxformat;

import com.intellij.plugins.haxe.ide.formatter.settings.HaxeBodyPlacement;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyle;
import consulo.haxe.localize.HaxeCodeStyleBundleLocalize;
import consulo.language.codeStyle.BraceStyle;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.localize.LocalizeValue;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Applies the keys of an hxformat.json on top of
 * {@link HxformatDefaultProfile}. It reads every key path it knows and marks
 * each one it maps as consumed. Every key it cannot honor is reported,
 * either as a note naming the limit or as the bare config path.
 * <p>
 * Where the formatter reproduces one of the tool's wrap rules, the mapper
 * "lifts" the rule: it copies the value of the rule's matching condition
 * into the corresponding threshold property.
 */
public final class HxformatJsonMapper {
  // WhitespacePolicy values that put a space AFTER the token / BEFORE it
  private static final Set<String> SPACE_AFTER_POLICIES = Set.of("after", "onlyAfter", "around");
  private static final Set<String> SPACE_BEFORE_POLICIES = Set.of("before", "onlyBefore", "around");
  /** betweenImportsLevel value -> the grouping depth; "all" separates every import, which a depth past any real package reproduces. */
  private static final Map<String, Integer> IMPORT_LEVEL_DEPTHS = Map.of(
    "all", 99,
    "firstLevelPackage", 1,
    "secondLevelPackage", 2,
    "thirdLevelPackage", 3,
    "fourthLevelPackage", 4,
    "fifthLevelPackage", 5);

  private static final List<String> CONSTRUCTS_WITHOUT_WRAP_SETTING = List.of(
    "wrapping.typeParameter", "wrapping.metadataCallParameter", "wrapping.casePattern", "wrapping.anonType");
  private static final List<String> SHARP_PARENS = List.of("whitespace.parenConfig.sharpConditionParens");
  private static final List<String> MEMBER_BLANK_SECTIONS = List.of(
    "emptyLines.macroClassEmptyLines", "emptyLines.abstractEmptyLines", "emptyLines.externClassEmptyLines",
    "emptyLines.interfaceEmptyLines", "emptyLines.enumEmptyLines", "emptyLines.typedefEmptyLines",
    "emptyLines.enumAbstractEmptyLines");
  private static final List<String> BRACKET_CONSTRUCTS = List.of(
    "accessBrackets", "comprehensionBrackets", "arrayLiteralBrackets", "mapLiteralBrackets", "unknownBrackets");

  /**
   * Keys with only ONE value the formatter can honor, because it has no
   * setting for any other; any other value is reported. The keys are in the
   * config's section order, which is also the order of the reports. The
   * per-construct curly overrides are not listed, because the value they
   * accept depends on the global keys.
   */
  private static final Map<String, String> FIXED_VALUES = inSectionOrder(
    "disableFormatting", "false",
    // indentation
    "indentation.conditionalPolicy", "aligned",
    "indentation.indentCaseLabels", "true",
    "indentation.indentObjectLiteral", "true",
    "indentation.indentComplexValueExpressions", "false",
    "indentation.trailingWhitespace", "false",
    // wrapping: array matrices are never column-aligned
    "wrapping.arrayMatrixWrap", "noMatrixWrap",
    // lineEnds
    "lineEnds.rightCurly", "both",
    "lineEnds.sharp", "after",
    "lineEnds.caseColon", "after",
    "lineEnds.metadataType", "none",
    "lineEnds.metadataVar", "none",
    "lineEnds.metadataFunction", "none",
    "lineEnds.metadataOther", "none",
    // sameLine
    "sameLine.anonFunctionBody", "same",
    "sameLine.comprehensionFor", "same",
    "sameLine.untypedBody", "same",
    "sameLine.returnBody", "same",
    "sameLine.ifElseSemicolonNextLine", "true",
    "sameLine.expressionIfWithBlocks", "false",
    // whitespace
    "whitespace.dotPolicy", "none",
    "whitespace.colonPolicy", "none",
    "whitespace.caseColonPolicy", "onlyAfter",
    "whitespace.semicolonPolicy", "onlyAfter",
    "whitespace.intervalPolicy", "none",
    "whitespace.compressSuccessiveParenthesis", "true",
    "whitespace.bracesConfig.typedefBraces.openingPolicy", "before",
    "whitespace.bracesConfig.typedefBraces.closingPolicy", "onlyAfter",
    "whitespace.bracesConfig.typedefBraces.removeInnerWhenEmpty", "true",
    "whitespace.bracesConfig.anonTypeBraces.openingPolicy", "before",
    "whitespace.bracesConfig.anonTypeBraces.closingPolicy", "onlyAfter",
    "whitespace.bracesConfig.anonTypeBraces.removeInnerWhenEmpty", "true",
    "whitespace.bracesConfig.objectLiteralBraces.openingPolicy", "before",
    "whitespace.bracesConfig.objectLiteralBraces.closingPolicy", "onlyAfter",
    "whitespace.bracesConfig.objectLiteralBraces.removeInnerWhenEmpty", "true",
    "whitespace.bracesConfig.unknownBraces.openingPolicy", "before",
    "whitespace.bracesConfig.unknownBraces.closingPolicy", "onlyAfter",
    "whitespace.bracesConfig.unknownBraces.removeInnerWhenEmpty", "true",
    // emptyLines: boundaries finer than the formatter's one set of member
    // blank-line settings, so only the tool's defaults can be honored.
    // afterReturn and afterBlocks at their Remove default are covered by the
    // beforeRightCurly maximum and the rules that join keywords
    "emptyLines.classEmptyLines.betweenStaticVars", "0",
    "emptyLines.classEmptyLines.afterVars", "1",
    "emptyLines.classEmptyLines.afterStaticFunctions", "1",
    "emptyLines.classEmptyLines.betweenStaticFunctions", "1",
    "emptyLines.classEmptyLines.afterPrivateFunctions", "1",
    "emptyLines.classEmptyLines.existingBetweenFields", "keep",
    "emptyLines.conditionalsEmptyLines.afterIf", "0",
    "emptyLines.conditionalsEmptyLines.beforeElse", "0",
    "emptyLines.conditionalsEmptyLines.afterElse", "0",
    "emptyLines.conditionalsEmptyLines.beforeEnd", "0",
    "emptyLines.conditionalsEmptyLines.beforeError", "0",
    "emptyLines.conditionalsEmptyLines.afterError", "0",
    "emptyLines.afterReturn", "remove",
    "emptyLines.afterBlocks", "remove",
    "emptyLines.finalNewline", "true",
    "emptyLines.beforePackage", "0",
    "emptyLines.lineCommentsBetweenTypes", "keep",
    "emptyLines.lineCommentsBetweenFunctions", "keep",
    "emptyLines.importAndUsing.beforeUsing", "1");

  /** The bodies whose placements "keep control statement in one line" stands for. */
  private static final List<CodeStyleProperty<HaxeBodyPlacement>> STATEMENT_BODIES = List.of(
    HaxeCodeStyle.IF_BODY_PLACEMENT,
    HaxeCodeStyle.ELSE_BODY_PLACEMENT,
    HaxeCodeStyle.FOR_BODY_PLACEMENT,
    HaxeCodeStyle.WHILE_BODY_PLACEMENT,
    HaxeCodeStyle.DO_WHILE_BODY_PLACEMENT,
    HaxeCodeStyle.TRY_BODY_PLACEMENT,
    HaxeCodeStyle.CATCH_BODY_PLACEMENT);

  /** The thresholds of one literal kind; null for a threshold the kind lacks. */
  private record LiteralThresholds(@Nullable CodeStyleProperty<Integer> keepItemCount,
                                   @Nullable CodeStyleProperty<Integer> keepTotalLength,
                                   @Nullable CodeStyleProperty<Integer> fillEqualItemLength,
                                   @Nullable CodeStyleProperty<Integer> fillEqualItemCount,
                                   @Nullable CodeStyleProperty<Integer> fillItemLength,
                                   @Nullable CodeStyleProperty<Integer> fillItemCount,
                                   @Nullable CodeStyleProperty<Integer> chopItemLength,
                                   @Nullable CodeStyleProperty<Integer> chopTotalLength,
                                   @Nullable CodeStyleProperty<Integer> chopItemCount) {
  }

  private static final LiteralThresholds ARRAY_THRESHOLDS = new LiteralThresholds(
    null,
    HaxeCodeStyle.ARRAY_KEEP_TOTAL_LENGTH,
    HaxeCodeStyle.ARRAY_FILL_EQUAL_ITEM_LENGTH,
    HaxeCodeStyle.ARRAY_FILL_EQUAL_ITEM_COUNT,
    HaxeCodeStyle.ARRAY_FILL_ITEM_LENGTH,
    HaxeCodeStyle.ARRAY_FILL_ITEM_COUNT,
    HaxeCodeStyle.ARRAY_CHOP_ITEM_LENGTH,
    null,
    HaxeCodeStyle.ARRAY_CHOP_ITEM_COUNT);

  private static final LiteralThresholds MAP_THRESHOLDS = new LiteralThresholds(
    null,
    HaxeCodeStyle.MAP_KEEP_TOTAL_LENGTH,
    HaxeCodeStyle.MAP_FILL_EQUAL_ITEM_LENGTH,
    HaxeCodeStyle.MAP_FILL_EQUAL_ITEM_COUNT,
    HaxeCodeStyle.MAP_FILL_ITEM_LENGTH,
    HaxeCodeStyle.MAP_FILL_ITEM_COUNT,
    HaxeCodeStyle.MAP_CHOP_ITEM_LENGTH,
    null,
    HaxeCodeStyle.MAP_CHOP_ITEM_COUNT);

  private static final LiteralThresholds OBJECT_THRESHOLDS = new LiteralThresholds(
    HaxeCodeStyle.OBJECT_KEEP_ITEM_COUNT,
    null,
    null,
    null,
    null,
    null,
    HaxeCodeStyle.OBJECT_CHOP_ITEM_LENGTH,
    HaxeCodeStyle.OBJECT_CHOP_TOTAL_LENGTH,
    HaxeCodeStyle.OBJECT_CHOP_ITEM_COUNT);

  /** The four split thresholds of one operator chain kind. */
  private record ChainThresholds(CodeStyleProperty<Integer> lineLength,
                                 CodeStyleProperty<Integer> itemLength,
                                 CodeStyleProperty<Integer> itemCount,
                                 CodeStyleProperty<Integer> totalLength) {
  }

  private static final ChainThresholds BOOL_CHAIN_THRESHOLDS = new ChainThresholds(
    HaxeCodeStyle.BOOL_CHAIN_SPLIT_LINE_LENGTH,
    HaxeCodeStyle.BOOL_CHAIN_SPLIT_ITEM_LENGTH,
    HaxeCodeStyle.BOOL_CHAIN_SPLIT_ITEM_COUNT,
    HaxeCodeStyle.BOOL_CHAIN_SPLIT_TOTAL_LENGTH);

  private static final ChainThresholds ADD_CHAIN_THRESHOLDS = new ChainThresholds(
    HaxeCodeStyle.ADD_CHAIN_SPLIT_LINE_LENGTH,
    HaxeCodeStyle.ADD_CHAIN_SPLIT_ITEM_LENGTH,
    HaxeCodeStyle.ADD_CHAIN_SPLIT_ITEM_COUNT,
    HaxeCodeStyle.ADD_CHAIN_SPLIT_TOTAL_LENGTH);

  private final CodeStyleSettings settings;
  private final CodeStyleValues style;
  private final JsonNode root;
  private final Set<String> consumed = new LinkedHashSet<>();
  private final List<String> unsupported = new ArrayList<>();
  // emptyLines.maxAnywhereInFile clamps EVERY other blank-line count
  private int blankLinesClamp = Integer.MAX_VALUE;

  /** Applies the config to the settings and returns what could not be honored: bare config paths and explained notes. */
  public static List<String> apply(CodeStyleSettings settings, JsonNode root) {
    HxformatJsonMapper mapper = new HxformatJsonMapper(settings, root);
    mapper.applyAll();
    return mapper.unsupported;
  }

  private HxformatJsonMapper(CodeStyleSettings settings, JsonNode root) {
    this.settings = settings;
    this.style = HaxeCodeStyle.of(settings);
    this.root = root;
  }

  private void applyAll() {
    // `excludes` holds CLI file globs - no code-style meaning in the IDE
    consumed.add("excludes");
    // editor metadata naming a JSON schema, not a formatter setting
    consumed.add("$schema");
    FIXED_VALUES.forEach(this::acceptOnly);
    applyIndentation();
    applyWrapping();
    applyLineEnds();
    applySameLine();
    applyWhitespace();
    applyEmptyLines();
    collectLeftovers(root, "");
  }

  /**
   * The indent unit is {@code character}: one tab, or that many spaces.
   * {@code tabWidth} is the width of a tab character, so it is the indent
   * size only while indenting with tabs.
   */
  private void applyIndentation() {
    Integer tabWidth = intVal("indentation.tabWidth");
    if (tabWidth != null) {
      setNumber(StandardCodeStyle.TAB_SIZE, tabWidth);
    }
    String character = indentCharacter();
    if (character == null && tabWidth == null) return;
    boolean spaces = character != null && !"tab".equals(character);
    if (character != null) {
      style.set(StandardCodeStyle.USE_TAB_CHARACTER, !spaces);
    }
    int unit = spaces ? character.length() : style.get(StandardCodeStyle.TAB_SIZE);
    setNumber(StandardCodeStyle.INDENT_SIZE, unit);
    setNumber(StandardCodeStyle.CONTINUATION_INDENT_SIZE, unit * HxformatDefaults.CONTINUATION_STEPS);
  }

  /** Sets a number of the config, at most what the property can have: the scheme would lose a larger one when it is read again. */
  private void setNumber(CodeStyleProperty<Integer> property, int value) {
    style.set(property, Math.clamp(value, property.getMin(), property.getMax()));
  }

  @SafeVarargs
  private void setFlags(boolean value, CodeStyleProperty<Boolean>... properties) {
    for (CodeStyleProperty<Boolean> property : properties) {
      style.set(property, value);
    }
  }

  /** The indentation.character value when it is "tab" or a run of spaces; anything else is reported and counts as absent. */
  @Nullable
  private String indentCharacter() {
    String character = str("indentation.character");
    if (character == null || "tab".equals(character) || isSpaceRun(character)) return character;
    unsupported.add(HaxeCodeStyleBundleLocalize.hxformatUnsupportedIndentCharacter(character).get());
    return null;
  }

  private static boolean isSpaceRun(String text) {
    return !text.isEmpty() && text.chars().allMatch(c -> c == ' ');
  }

  private void applyWrapping() {
    Integer margin = intVal("wrapping.maxLineLength");
    if (margin != null) {
      setNumber(StandardCodeStyle.RIGHT_MARGIN, margin);
    }
    applyLiteralRules("wrapping.arrayWrap", ARRAY_THRESHOLDS);
    applyLiteralRules("wrapping.mapWrap", MAP_THRESHOLDS);
    applyLiteralRules("wrapping.objectLiteral", OBJECT_THRESHOLDS);
    wrapConstruct("wrapping.methodChain", StandardCodeStyle.METHOD_CALL_CHAIN_WRAP);
    wrapConstruct("wrapping.implementsExtends", StandardCodeStyle.EXTENDS_LIST_WRAP);
    wrapConstruct("wrapping.functionSignature", StandardCodeStyle.METHOD_PARAMETERS_WRAP);
    wrapConstruct("wrapping.anonFunctionSignature", StandardCodeStyle.METHOD_PARAMETERS_WRAP);
    wrapConstruct("wrapping.callParameter", StandardCodeStyle.CALL_PARAMETERS_WRAP);
    // the &&/|| and +/- chains follow their own rules, fed from the
    // thresholds (HaxeOperatorChainRules), not a single wrap policy.
    // BINARY_OPERATION_WRAP stays off, so a margin wrap never competes with
    // a chopped method chain
    applyChainRules("wrapping.opBoolChain", BOOL_CHAIN_THRESHOLDS);
    applyChainRules("wrapping.opAddSubChain", ADD_CHAIN_THRESHOLDS);
    reportUnsupportedSubtrees(CONSTRUCTS_WITHOUT_WRAP_SETTING, HaxeCodeStyleBundleLocalize::hxformatUnsupportedNoWrapTarget);
    applyMultiVar();
  }

  /**
   * Lifts the split width and the fill item length from matching rules. The
   * tool's joining of short multi-var declarations is not reproduced, so
   * the section is always reported.
   */
  private void applyMultiVar() {
    if (node("wrapping.multiVar") == null) return;
    markConsumedSubtree("wrapping.multiVar");
    JsonNode rules = node("wrapping.multiVar.rules");
    if (rules != null && rules.isArray()) {
      for (JsonNode rule : rules) {
        String type = rule.path("type").asString("");
        Integer line = conditionValue(rule, "lineLength >= n");
        if ("onePerLineAfterFirst".equals(type) && line != null) {
          setNumber(HaxeCodeStyle.MULTI_VAR_SPLIT_WIDTH, line);
        }
        Integer shortItem = conditionValue(rule, "anyItemLength <= n");
        if ("fillLine".equals(type) && shortItem != null) {
          setNumber(HaxeCodeStyle.MULTI_VAR_FILL_ITEM_LENGTH, shortItem);
        }
      }
    }
    unsupported.add(HaxeCodeStyleBundleLocalize.hxformatUnsupportedMultiVar().get());
  }

  /**
   * Maps a construct onto one wrap policy. The tool picks the FIRST rule
   * whose conditions all hold, but a construct here has only one policy.
   * That policy comes from the rule that fires on a margin overflow; the
   * guard rules before it in the tool's defaults ("itemCount <= 3 and NOT
   * exceeding -> noWrap") must not win. Without an overflow rule, the first
   * rule decides, then defaultWrap. Rules are reported, since one policy only
   * approximates them.
   */
  private void wrapConstruct(String path, CodeStyleProperty<WrapType> property) {
    JsonNode construct = node(path);
    if (construct == null) return;
    markConsumedSubtree(path);
    if (hasRules(construct)) {
      unsupported.add(HaxeCodeStyleBundleLocalize.hxformatUnsupportedRules(path).get());
    }
    applyWrapType(construct, property);
  }

  /**
   * Maps wrapping.arrayWrap, mapWrap or objectLiteral. The overflow rule, or
   * defaultWrap, sets the array wrap policy as for any construct. The item
   * rules that HaxeLiteralItemRules reproduces are lifted into the kind's
   * thresholds. A rule of a shape the kind has no threshold for is reported.
   */
  private void applyLiteralRules(String path, LiteralThresholds thresholds) {
    JsonNode construct = node(path);
    if (construct == null) return;
    markConsumedSubtree(path);
    applyWrapType(construct, StandardCodeStyle.ARRAY_INITIALIZER_WRAP);
    if (!hasRules(construct)) return;
    boolean allLifted = true;
    for (JsonNode rule : construct.get("rules")) {
      allLifted &= liftLiteralRule(rule, thresholds);
    }
    if (!allLifted) {
      unsupported.add(HaxeCodeStyleBundleLocalize.hxformatUnsupportedArrayRules(path).get());
    }
  }

  /**
   * Lifts one literal rule into its thresholds. These shapes are accepted:
   * <ul>
   * <li>noWrap with totalItemLength, or with itemCount (whose
   * exceedsMaxLineLength guard HaxeLiteralItemRules applies itself);</li>
   * <li>onePerLine with anyItemLength, totalItemLength or itemCount, and its
   * hasMultilineItems and exceedsMaxLineLength forms, which
   * HaxeLiteralItemRules applies itself;</li>
   * <li>fillLineWithLeadingBreak with allItemLengths and itemCount, with or
   * without equalItemLengths.</li>
   * </ul>
   * Returns false for any other shape, and for a threshold the kind lacks.
   */
  private boolean liftLiteralRule(JsonNode rule, LiteralThresholds thresholds) {
    String type = rule.path("type").asString("");
    boolean builtIn = conditionValue(rule, "hasMultilineItems") != null || conditionValue(rule, "exceedsMaxLineLength") != null;
    boolean equalLengths = conditionValue(rule, "equalItemLengths") != null;
    return switch (type) {
      case "noWrap" -> lift(rule, "totalItemLength <= n", thresholds.keepTotalLength())
                       | lift(rule, "itemCount <= n", thresholds.keepItemCount());
      case "onePerLine" -> builtIn
                           || lift(rule, "anyItemLength >= n", thresholds.chopItemLength())
                              | lift(rule, "totalItemLength >= n", thresholds.chopTotalLength())
                              | lift(rule, "itemCount >= n", thresholds.chopItemCount());
      case "fillLineWithLeadingBreak" -> equalLengths
                                         ? lift(rule, "allItemLengths <= n", thresholds.fillEqualItemLength())
                                           & lift(rule, "itemCount >= n", thresholds.fillEqualItemCount())
                                         : lift(rule, "allItemLengths <= n", thresholds.fillItemLength())
                                           & lift(rule, "itemCount >= n", thresholds.fillItemCount());
      default -> false;
    };
  }

  /** Sets the threshold from the rule's condition; false when the condition is absent or the kind lacks the threshold. */
  private boolean lift(JsonNode rule, String condition, @Nullable CodeStyleProperty<Integer> threshold) {
    Integer value = conditionValue(rule, condition);
    if (value == null || threshold == null) return false;
    setNumber(threshold, value);
    return true;
  }

  private static boolean hasRules(JsonNode construct) {
    JsonNode rules = construct.get("rules");
    return rules != null && rules.isArray() && !rules.isEmpty();
  }

  /** The construct's wrap policy: its first rule firing on overflow, else its first rule, else defaultWrap. */
  private void applyWrapType(JsonNode construct, CodeStyleProperty<WrapType> property) {
    String type = null;
    if (hasRules(construct)) {
      for (JsonNode rule : construct.get("rules")) {
        JsonNode ruleType = rule.get("type");
        if (ruleType == null) continue;
        if (type == null) type = ruleType.asString();
        if (firesOnOverflow(rule)) {
          type = ruleType.asString();
          break;
        }
      }
    }
    if (type == null && construct.get("defaultWrap") != null) {
      type = construct.get("defaultWrap").asString();
    }
    if (type == null) return;
    style.set(property, switch (type) {
      case "onePerLine", "onePerLineAfterFirst", "equalNumber" -> WrapType.CHOP_DOWN_IF_LONG;
      case "fillLine", "fillLineWithLeadingBreak" -> WrapType.NORMAL;
      default -> WrapType.NONE; // noWrap, keep
    });
  }

  /**
   * Whether the rule has an exceedsMaxLineLength condition that asks for an
   * overflow: value 1, or no value. The tool reads any other value as "not
   * exceeding", the guard form.
   */
  private static boolean firesOnOverflow(JsonNode rule) {
    JsonNode conditions = rule.get("conditions");
    if (conditions == null || !conditions.isArray()) return false;
    for (JsonNode condition : conditions) {
      boolean overflow = "exceedsMaxLineLength".equals(condition.path("cond").asString(""))
                         && condition.path("value").asInt(1) == 1;
      if (overflow) return true;
    }
    return false;
  }

  private void applyLineEnds() {
    String leftCurly = str("lineEnds.leftCurly");
    if (leftCurly != null) {
      BraceStyle braceStyle = "after".equals(leftCurly) ? BraceStyle.EndOfLine : BraceStyle.NextLine;
      style.set(StandardCodeStyle.BRACE_STYLE, braceStyle);
      style.set(StandardCodeStyle.METHOD_BRACE_STYLE, braceStyle);
    }
    String emptyCurly = str("lineEnds.emptyCurly");
    if (emptyCurly != null) {
      setFlags("noBreak".equals(emptyCurly),
               StandardCodeStyle.KEEP_SIMPLE_BLOCKS_IN_ONE_LINE,
               StandardCodeStyle.KEEP_SIMPLE_METHODS_IN_ONE_LINE,
               StandardCodeStyle.KEEP_SIMPLE_LAMBDAS_IN_ONE_LINE);
    }
    String lineEnd = str("lineEnds.lineEndCharacter");
    if (lineEnd != null) {
      settings.LINE_SEPARATOR = switch (lineEnd) {
        case "LF" -> "\n";
        case "CRLF" -> "\r\n";
        case "CR" -> "\r";
        default -> null; // auto - detect per file
      };
    }
    // per-construct curly overrides are honored only when they restate what
    // the global keys already produce; object literals always use the After
    // style here, whatever BRACE_STYLE says
    String effectiveLeft = leftCurly == null ? "after" : leftCurly;
    String effectiveEmpty = emptyCurly == null ? "noBreak" : emptyCurly;
    for (String construct : List.of("blockCurly", "anonFunctionCurly", "anonTypeCurly", "typedefCurly")) {
      curlyOverride("lineEnds." + construct, effectiveLeft, effectiveEmpty);
    }
    curlyOverride("lineEnds.objectLiteralCurly", "after", effectiveEmpty);
  }

  private void curlyOverride(String path, String supportedLeft, String supportedEmpty) {
    if (node(path) == null) return;
    acceptOnly(path + ".leftCurly", supportedLeft);
    acceptOnly(path + ".rightCurly", "both");
    acceptOnly(path + ".emptyCurly", supportedEmpty);
  }

  private void applySameLine() {
    onNewLine("sameLine.ifElse", StandardCodeStyle.ELSE_ON_NEW_LINE);
    onNewLine("sameLine.doWhile", StandardCodeStyle.WHILE_ON_NEW_LINE);
    onNewLine("sameLine.tryCatch", StandardCodeStyle.CATCH_ON_NEW_LINE);
    applyEquals("sameLine.elseIf", "same", StandardCodeStyle.SPECIAL_ELSE_IF_TREATMENT);
    bodyPlacement("sameLine.ifBody", HaxeCodeStyle.IF_BODY_PLACEMENT);
    bodyPlacement("sameLine.elseBody", HaxeCodeStyle.ELSE_BODY_PLACEMENT);
    bodyPlacement("sameLine.forBody", HaxeCodeStyle.FOR_BODY_PLACEMENT);
    bodyPlacement("sameLine.whileBody", HaxeCodeStyle.WHILE_BODY_PLACEMENT);
    bodyPlacement("sameLine.doWhileBody", HaxeCodeStyle.DO_WHILE_BODY_PLACEMENT);
    bodyPlacement("sameLine.tryBody", HaxeCodeStyle.TRY_BODY_PLACEMENT);
    bodyPlacement("sameLine.catchBody", HaxeCodeStyle.CATCH_BODY_PLACEMENT);
    // the engine reads the per-construct placements; the common checkbox
    // only mirrors them for the settings UI
    boolean anyOnNextLine = STATEMENT_BODIES.stream().anyMatch(property -> style.get(property) == HaxeBodyPlacement.NEXT_LINE);
    style.set(StandardCodeStyle.KEEP_CONTROL_STATEMENT_IN_ONE_LINE, !anyOnNextLine);
    applyEquals("sameLine.functionBody", "next", HaxeCodeStyle.FUNCTION_EXPRESSION_BODY_ON_NEXT_LINE);
    applyEquals("sameLine.returnBodySingleLine", "same", HaxeCodeStyle.RETURN_VALUE_ON_SAME_LINE);
    bodyPlacement("sameLine.caseBody", HaxeCodeStyle.CASE_BODY_PLACEMENT);
    bodyPlacement("sameLine.expressionIf", HaxeCodeStyle.VALUE_IF_BODY_PLACEMENT);
    bodyPlacement("sameLine.expressionTry", HaxeCodeStyle.VALUE_TRY_BODY_PLACEMENT);
    bodyPlacement("sameLine.expressionCase", HaxeCodeStyle.VALUE_CASE_BODY_PLACEMENT);
  }

  private void applyWhitespace() {
    applyKeywordAndOperatorSpacing();
    applyTypeAndArrowSpacing();
    String interpolation = str("whitespace.formatStringInterpolation");
    if (interpolation != null && !"true".equals(interpolation)) {
      unsupported.add(HaxeCodeStyleBundleLocalize.hxformatUnsupportedStringInterpolation().get());
    }
    applyEquals("whitespace.addLineCommentSpace", "true", HaxeCodeStyle.ADD_LINE_COMMENT_SPACE);
    applyParenConfig();
    applyBracesConfig();
    applyBracketConfig();
  }

  private void applyKeywordAndOperatorSpacing() {
    spaceAfterKeyword("whitespace.ifPolicy", StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES);
    spaceAfterKeyword("whitespace.whilePolicy", StandardCodeStyle.SPACE_BEFORE_WHILE_PARENTHESES);
    spaceAfterKeyword("whitespace.doPolicy", StandardCodeStyle.SPACE_BEFORE_WHILE_PARENTHESES);
    spaceAfterKeyword("whitespace.forPolicy", StandardCodeStyle.SPACE_BEFORE_FOR_PARENTHESES);
    spaceAfterKeyword("whitespace.switchPolicy", StandardCodeStyle.SPACE_BEFORE_SWITCH_PARENTHESES);
    spaceAfterKeyword("whitespace.catchPolicy", StandardCodeStyle.SPACE_BEFORE_CATCH_PARENTHESES);
    spaceAfterKeyword("whitespace.tryPolicy", StandardCodeStyle.SPACE_BEFORE_TRY_LBRACE);
    applyEquals("whitespace.binopPolicy", "around",
                StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_LOGICAL_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_EQUALITY_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_RELATIONAL_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_ADDITIVE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_MULTIPLICATIVE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_BITWISE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_SHIFT_OPERATORS);
    applyEquals("whitespace.ternaryPolicy", "around",
                StandardCodeStyle.SPACE_BEFORE_QUEST,
                StandardCodeStyle.SPACE_AFTER_QUEST,
                StandardCodeStyle.SPACE_BEFORE_COLON,
                StandardCodeStyle.SPACE_AFTER_COLON);
    String comma = str("whitespace.commaPolicy");
    if (comma != null) {
      style.set(StandardCodeStyle.SPACE_BEFORE_COMMA, SPACE_BEFORE_POLICIES.contains(comma));
      setFlags(SPACE_AFTER_POLICIES.contains(comma),
               StandardCodeStyle.SPACE_AFTER_COMMA,
               StandardCodeStyle.SPACE_AFTER_COMMA_IN_TYPE_ARGUMENTS);
    }
  }

  private void applyTypeAndArrowSpacing() {
    String typeHint = str("whitespace.typeHintColonPolicy");
    if (typeHint != null) {
      style.set(HaxeCodeStyle.SPACE_BEFORE_TYPE_REFERENCE_COLON, SPACE_BEFORE_POLICIES.contains(typeHint));
      style.set(HaxeCodeStyle.SPACE_AFTER_TYPE_REFERENCE_COLON, SPACE_AFTER_POLICIES.contains(typeHint));
    }
    applyEquals("whitespace.typeCheckColonPolicy", "around", HaxeCodeStyle.SPACE_AROUND_TYPE_CHECK_COLON);
    String paramOpen = str("whitespace.typeParamOpenPolicy");
    String paramClose = str("whitespace.typeParamClosePolicy");
    if (paramOpen != null || paramClose != null) {
      style.set(HaxeCodeStyle.SPACE_WITHIN_TYPE_PARAMETERS, "around".equals(paramOpen) || "around".equals(paramClose));
    }
    applyEquals("whitespace.typeExtensionPolicy", "after", HaxeCodeStyle.STRUCTURE_EXTENSION_ON_OWN_LINE);
    applyEquals("whitespace.arrowFunctionsPolicy", "around", HaxeCodeStyle.SPACE_AROUND_ARROW);
    applyEquals("whitespace.functionTypeHaxe4Policy", "around", HaxeCodeStyle.SPACE_AROUND_FUNCTION_TYPE_ARROW);
    applyEquals("whitespace.functionTypeHaxe3Policy", "around", HaxeCodeStyle.SPACE_AROUND_OLD_FUNCTION_TYPE_ARROW);
    String objectFieldColon = str("whitespace.objectFieldColonPolicy");
    if (objectFieldColon != null) {
      style.set(HaxeCodeStyle.SPACE_BEFORE_OBJECT_FIELD_COLON, SPACE_BEFORE_POLICIES.contains(objectFieldColon));
      style.set(HaxeCodeStyle.SPACE_AFTER_OBJECT_FIELD_COLON, SPACE_AFTER_POLICIES.contains(objectFieldColon));
    }
  }

  private void applyParenConfig() {
    openClose("whitespace.parenConfig.metadataParens", List.of(HaxeCodeStyle.SPACE_WITHIN_METADATA_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.callParens",
              List.of(StandardCodeStyle.SPACE_WITHIN_METHOD_CALL_PARENTHESES),
              List.of(StandardCodeStyle.SPACE_BEFORE_METHOD_CALL_PARENTHESES));
    openClose("whitespace.parenConfig.funcParamParens",
              List.of(StandardCodeStyle.SPACE_WITHIN_METHOD_PARENTHESES),
              List.of(StandardCodeStyle.SPACE_BEFORE_METHOD_PARENTHESES));
    openClose("whitespace.parenConfig.anonFuncParamParens", List.of(StandardCodeStyle.SPACE_WITHIN_METHOD_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.expressionParens", List.of(StandardCodeStyle.SPACE_WITHIN_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.conditionParens",
              List.of(StandardCodeStyle.SPACE_WITHIN_IF_PARENTHESES,
                      StandardCodeStyle.SPACE_WITHIN_WHILE_PARENTHESES,
                      StandardCodeStyle.SPACE_WITHIN_FOR_PARENTHESES,
                      StandardCodeStyle.SPACE_WITHIN_SWITCH_PARENTHESES,
                      StandardCodeStyle.SPACE_WITHIN_CATCH_PARENTHESES),
              List.of());
    openClose("whitespace.parenConfig.ifConditionParens", List.of(StandardCodeStyle.SPACE_WITHIN_IF_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.switchConditionParens", List.of(StandardCodeStyle.SPACE_WITHIN_SWITCH_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.whileConditionParens", List.of(StandardCodeStyle.SPACE_WITHIN_WHILE_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.catchParens", List.of(StandardCodeStyle.SPACE_WITHIN_CATCH_PARENTHESES), List.of());
    openClose("whitespace.parenConfig.forLoopParens", List.of(StandardCodeStyle.SPACE_WITHIN_FOR_PARENTHESES), List.of());
    reportUnsupportedSubtrees(SHARP_PARENS, HaxeCodeStyleBundleLocalize::hxformatUnsupportedSharpParens);
  }

  private void applyBracesConfig() {
    openClose("whitespace.bracesConfig.blockBraces",
              List.of(),
              List.of(StandardCodeStyle.SPACE_BEFORE_METHOD_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_IF_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_ELSE_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_DO_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_WHILE_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_FOR_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_SWITCH_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_TRY_LBRACE,
                      StandardCodeStyle.SPACE_BEFORE_CATCH_LBRACE));
  }

  /** One flag stands for every bracket construct: a space within any of them puts it within all. */
  private void applyBracketConfig() {
    Boolean within = null;
    for (String construct : BRACKET_CONSTRUCTS) {
      String path = "whitespace.bracketConfig." + construct;
      if (node(path) == null) continue;
      String opening = str(path + ".openingPolicy");
      String closing = str(path + ".closingPolicy");
      acceptOnly(path + ".removeInnerWhenEmpty", "true");
      if (opening != null || closing != null) {
        boolean constructWithin = spaceWithin(opening, closing);
        within = within == null ? constructWithin : within | constructWithin;
      }
    }
    if (within != null) {
      style.set(StandardCodeStyle.SPACE_WITHIN_BRACKETS, within);
    }
  }

  private void applyEmptyLines() {
    Integer maxAnywhere = intVal("emptyLines.maxAnywhereInFile");
    if (maxAnywhere != null) {
      blankLinesClamp = maxAnywhere;
      setNumber(StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE, maxAnywhere);
      setNumber(StandardCodeStyle.KEEP_BLANK_LINES_IN_DECLARATIONS, maxAnywhere);
    }
    applyBlankLineCount("emptyLines.afterPackage", StandardCodeStyle.BLANK_LINES_AFTER_PACKAGE);
    // an exact count, so it is both the minimum and the maximum
    applyBlankLineCount("emptyLines.betweenTypes",
                        StandardCodeStyle.BLANK_LINES_AROUND_CLASS, HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_TYPES);
    applyBlankLineCount("emptyLines.betweenSingleLineTypes", HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_SINGLE_LINE_TYPES);
    applyBlankLineCount("emptyLines.afterFileHeaderComment", HaxeCodeStyle.MINIMUM_BLANK_LINES_AFTER_FILE_HEADER);
    applyBlankLineCount("emptyLines.classEmptyLines.betweenVars", StandardCodeStyle.BLANK_LINES_AROUND_FIELD);
    applyBlankLineCount("emptyLines.classEmptyLines.betweenFunctions", StandardCodeStyle.BLANK_LINES_AROUND_METHOD);
    applyBlankLineCount("emptyLines.classEmptyLines.beginType", StandardCodeStyle.BLANK_LINES_AFTER_CLASS_HEADER);
    applyBlankLineCount("emptyLines.classEmptyLines.endType", StandardCodeStyle.BLANK_LINES_BEFORE_CLASS_END);
    applyBlockEdgeBlankLines();
    applyImportBlankLines();
    applyBlankLineCount("emptyLines.classEmptyLines.afterStaticVars", HaxeCodeStyle.BLANK_LINES_BETWEEN_FIELD_GROUPS);
    applyBlankLineCount("emptyLines.classEmptyLines.afterPrivateVars", HaxeCodeStyle.BLANK_LINES_BETWEEN_FIELD_GROUPS);
    reportUnsupportedSubtrees(MEMBER_BLANK_SECTIONS, HaxeCodeStyleBundleLocalize::hxformatUnsupportedMemberBlanks);
    // "ignore" keeps the written shape, which 0 also does here
    applyCommentPolicy("emptyLines.beforeDocCommentEmptyLines", HaxeCodeStyle.BLANK_LINES_BEFORE_FIELD_DOC_COMMENT);
    applyCommentPolicy("emptyLines.afterFieldsWithDocComments", HaxeCodeStyle.BLANK_LINES_AFTER_DOCUMENTED_FIELD);
  }

  /** The maximum blank lines at a block's edges: 0 for a "remove" policy, otherwise the file-wide maximum. */
  private void applyBlockEdgeBlankLines() {
    applyBlockEdge("emptyLines.beforeRightCurly",
                   StandardCodeStyle.KEEP_BLANK_LINES_BEFORE_RBRACE,
                   StandardCodeStyle.KEEP_BLANK_LINES_IN_DECLARATIONS);
    applyBlockEdge("emptyLines.afterLeftCurly",
                   HaxeCodeStyle.KEEP_BLANK_LINES_AFTER_LBRACE,
                   StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE);
    // beyond the brace rules, beforeBlocks affects only the blank line
    // between a case's ':' and its body
    applyBlockEdge("emptyLines.beforeBlocks",
                   HaxeCodeStyle.KEEP_BLANK_LINES_AFTER_CASE_COLON,
                   StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE);
    // the tool's exact count between stacked block comments becomes a maximum
    applyBlankLineCount("emptyLines.betweenMultilineComments", HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_MULTILINE_COMMENTS);
  }

  private void applyBlockEdge(String path, CodeStyleProperty<Integer> property, CodeStyleProperty<Integer> maximum) {
    String value = str(path);
    if (value == null) return;
    setNumber(property, "remove".equals(value) ? 0 : style.get(maximum));
  }

  private void applyImportBlankLines() {
    applyBlankLineCount("emptyLines.importAndUsing.beforeType",
                        StandardCodeStyle.BLANK_LINES_AFTER_IMPORTS, HaxeCodeStyle.MINIMUM_BLANK_LINES_AFTER_USING);
    Integer betweenImports = intVal("emptyLines.importAndUsing.betweenImports");
    String importsLevel = str("emptyLines.importAndUsing.betweenImportsLevel");
    if (betweenImports != null || importsLevel != null) {
      applyImportGrouping(betweenImports == null ? 1 : betweenImports,
                          importsLevel == null ? "all" : importsLevel);
    }
  }

  private void applyImportGrouping(int betweenImports, String level) {
    if (betweenImports == 0) {
      style.set(HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_IMPORTS, 0);
      style.set(HaxeCodeStyle.BLANK_LINES_BETWEEN_IMPORT_GROUPS, 0);
      return;
    }
    Integer depth = IMPORT_LEVEL_DEPTHS.get(level);
    if (depth == null) {
      // fullPackage compares the package WITHOUT the class name, but the
      // grouping key includes it, so imports of one package would still separate
      unsupported.add("emptyLines.importAndUsing.betweenImportsLevel=" + level);
      return;
    }
    setNumber(HaxeCodeStyle.BLANK_LINES_BETWEEN_IMPORT_GROUPS, Math.min(betweenImports, blankLinesClamp));
    setNumber(HaxeCodeStyle.IMPORT_GROUP_PACKAGE_DEPTH, depth);
  }

  /**
   * Reads an OpenClosePolicy object into two flags. "Within" is a space just
   * inside the pair: the opening policy puts one after '(', or the closing
   * policy one before ')'. "Before" is the opening policy's space before '('.
   */
  private void openClose(String path, List<CodeStyleProperty<Boolean>> within, List<CodeStyleProperty<Boolean>> before) {
    if (node(path) == null) return;
    String opening = str(path + ".openingPolicy");
    String closing = str(path + ".closingPolicy");
    acceptOnly(path + ".removeInnerWhenEmpty", "true");
    if (opening != null || closing != null) {
      boolean spaceWithin = spaceWithin(opening, closing);
      within.forEach(property -> style.set(property, spaceWithin));
    }
    if (opening != null) {
      boolean spaceBefore = SPACE_BEFORE_POLICIES.contains(opening);
      before.forEach(property -> style.set(property, spaceBefore));
    }
  }

  /** An OpenClosePolicy pair puts a space just inside: the opening one after the opener, or the closing one before the closer. */
  private static boolean spaceWithin(@Nullable String opening, @Nullable String closing) {
    return (opening != null && SPACE_AFTER_POLICIES.contains(opening))
           || (closing != null && SPACE_BEFORE_POLICIES.contains(closing));
  }

  /** A sameLine policy for a keyword after a block (next / same) into its on-new-line flag; keep is reported. */
  private void onNewLine(String path, CodeStyleProperty<Boolean> property) {
    String value = str(path);
    if (value == null) return;
    if ("keep".equals(value)) {
      unsupported.add(path + "=keep");
      return;
    }
    style.set(property, "next".equals(value));
  }

  /** A keyword's whitespace policy: a space after the keyword is the space before its parenthesis or brace. */
  private void spaceAfterKeyword(String path, CodeStyleProperty<Boolean> property) {
    String value = str(path);
    if (value == null) return;
    style.set(property, SPACE_AFTER_POLICIES.contains(value));
  }

  /** Sets the flags to whether the key holds the value; an absent key leaves the profile's flags. */
  @SafeVarargs
  private void applyEquals(String path, String flagValue, CodeStyleProperty<Boolean>... properties) {
    String value = str(path);
    if (value == null) return;
    setFlags(flagValue.equals(value), properties);
  }

  /** A doc-comment blank policy (one / none / ignore) into a minimum blank-line count. */
  private void applyCommentPolicy(String path, CodeStyleProperty<Integer> property) {
    String value = str(path);
    if (value == null) return;
    style.set(property, "one".equals(value) ? 1 : 0);
  }

  /**
   * Lifts an operator chain's thresholds from the matching rule shapes: an
   * onePerLineAfterFirst rule's itemCount, or its lineLength together with
   * anyItemLength, and a noWrap rule's totalItemLength guard. Other rule
   * shapes have no counterpart and are ignored.
   */
  private void applyChainRules(String path, ChainThresholds thresholds) {
    if (node(path) == null) return;
    markConsumedSubtree(path);
    JsonNode rules = node(path + ".rules");
    if (rules == null || !rules.isArray()) return;
    for (JsonNode rule : rules) {
      String type = rule.path("type").asString("");
      if ("onePerLineAfterFirst".equals(type)) {
        Integer count = conditionValue(rule, "itemCount >= n");
        if (count != null) {
          setNumber(thresholds.itemCount(), count);
        }
        Integer line = conditionValue(rule, "lineLength >= n");
        Integer item = conditionValue(rule, "anyItemLength >= n");
        if (line != null && item != null) {
          setNumber(thresholds.lineLength(), line);
          setNumber(thresholds.itemLength(), item);
        }
      }
      if ("noWrap".equals(type)) {
        Integer total = conditionValue(rule, "totalItemLength <= n");
        if (total != null) {
          setNumber(thresholds.totalLength(), total);
        }
      }
    }
  }

  @Nullable
  private static Integer conditionValue(JsonNode rule, String cond) {
    JsonNode conditions = rule.get("conditions");
    if (conditions == null || !conditions.isArray()) return null;
    for (JsonNode condition : conditions) {
      if (cond.equals(condition.path("cond").asString(""))) {
        JsonNode value = condition.get("value");
        return value == null || !value.canConvertToInt() ? null : value.intValue();
      }
    }
    return null;
  }

  /** A sameLine.*Body policy (next / same / keep) into a per-construct body placement. */
  private void bodyPlacement(String path, CodeStyleProperty<HaxeBodyPlacement> property) {
    String value = str(path);
    if (value == null) return;
    switch (value) {
      case "next" -> style.set(property, HaxeBodyPlacement.NEXT_LINE);
      case "same" -> style.set(property, HaxeBodyPlacement.SAME_LINE);
      case "keep" -> style.set(property, HaxeBodyPlacement.KEEP);
      default -> unsupported.add(path + "=" + value);
    }
  }

  /** An emptyLines count, capped by maxAnywhereInFile. */
  @SafeVarargs
  private void applyBlankLineCount(String path, CodeStyleProperty<Integer>... properties) {
    Integer value = intVal(path);
    if (value == null) return;
    for (CodeStyleProperty<Integer> property : properties) {
      setNumber(property, Math.min(value, blankLinesClamp));
    }
  }

  /** Reads the key and reports it when it holds anything but the supported value. */
  private void acceptOnly(String path, String supportedValue) {
    String value = str(path);
    if (value != null && !supportedValue.equals(value)) {
      unsupported.add(path + "=" + value);
    }
  }

  /** Consumes each present subtree whole and reports it with the message made of its path. */
  private void reportUnsupportedSubtrees(List<String> paths, Function<Object, LocalizeValue> message) {
    for (String path : paths) {
      if (node(path) == null) continue;
      markConsumedSubtree(path);
      unsupported.add(message.apply(path).get());
    }
  }

  private void markConsumedSubtree(String path) {
    JsonNode subtree = node(path);
    if (subtree != null) {
      markConsumed(subtree, path);
    }
  }

  private void markConsumed(JsonNode subtree, String path) {
    consumed.add(path);
    for (Map.Entry<String, JsonNode> field : subtree.properties()) {
      markConsumed(field.getValue(), path + "." + field.getKey());
    }
  }

  /** Reports every value that no mapping step read. */
  private void collectLeftovers(JsonNode subtree, String path) {
    if (subtree.isNull()) return;
    if (!subtree.isObject()) {
      if (!consumed.contains(path)) {
        unsupported.add(path);
      }
      return;
    }
    for (Map.Entry<String, JsonNode> field : subtree.properties()) {
      String childPath = path.isEmpty() ? field.getKey() : path + "." + field.getKey();
      if (consumed.contains(childPath)) continue;
      collectLeftovers(field.getValue(), childPath);
    }
  }

  @Nullable
  private String str(String path) {
    JsonNode value = node(path);
    if (value == null || value.isObject() || value.isArray()) return null;
    consumed.add(path);
    return value.asString();
  }

  @Nullable
  private Integer intVal(String path) {
    JsonNode value = node(path);
    if (value == null || !value.canConvertToInt()) return null;
    consumed.add(path);
    return value.asInt();
  }

  /** The value at the dotted path; a JSON null (the tool's "unset" for per-construct overrides) counts as absent. */
  @Nullable
  private JsonNode node(String path) {
    JsonNode current = root;
    // the dotted config path's segments
    for (String part : path.split("\\.")) {
      current = current.get(part);
      if (current == null || current.isNull()) return null;
    }
    return current;
  }

  /** The pairs as an insertion-ordered map (Map.of iterates in a per-run random order). */
  private static Map<String, String> inSectionOrder(String... pathsAndValues) {
    Map<String, String> map = new LinkedHashMap<>();
    for (int i = 0; i < pathsAndValues.length; i += 2) {
      map.put(pathsAndValues[i], pathsAndValues[i + 1]);
    }
    return map;
  }
}
