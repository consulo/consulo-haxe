package com.intellij.plugins.haxe.ide.formatter.hxformat;

import com.intellij.plugins.haxe.ide.formatter.settings.HaxeBodyPlacement;
import com.intellij.plugins.haxe.ide.formatter.settings.HaxeCodeStyle;
import consulo.language.codeStyle.BraceStyle;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;

/**
 * The complete settings that a DEFAULT hxformat.json (haxe-formatter 1.18)
 * stands for. The per-file override ({@link HxformatSettingsModifier}) and
 * the scheme importer install them first and then apply the config's own
 * keys on top ({@link HxformatJsonMapper}). There is one method per config
 * section, in the mapper's order, so each section reads side by side with
 * its mapping.
 */
public final class HxformatDefaultProfile {

  private HxformatDefaultProfile() {
  }

  public static void apply(CodeStyleSettings settings) {
    CodeStyleValues style = HaxeCodeStyle.of(settings);
    applyIndentation(style);
    applyWrapping(style);
    applyLineEnds(style);
    applySameLine(style);
    applyWhitespace(style);
    applyEmptyLines(style);
  }

  private static void applyIndentation(CodeStyleValues style) {
    // indentation.character="tab", tabWidth
    style.set(StandardCodeStyle.USE_TAB_CHARACTER, true);
    style.set(StandardCodeStyle.TAB_SIZE, HxformatDefaults.TAB_WIDTH);
    style.set(StandardCodeStyle.INDENT_SIZE, HxformatDefaults.TAB_WIDTH);
    // a wrapped declaration header (implementsExtends) continues TWO steps in
    style.set(StandardCodeStyle.CONTINUATION_INDENT_SIZE, HxformatDefaults.CONTINUATION_STEPS * HxformatDefaults.TAB_WIDTH);
    // indentation.conditionalPolicy=Aligned, applied to unformatted inactive branches too
    style.set(HaxeCodeStyle.ALIGN_INACTIVE_CONDITIONAL_BRANCHES, true);
    // haxe-formatter indents every comment to its scope, first-column ones
    // included, and always reindents the inner lines of plain /*..*/ comments
    style.set(StandardCodeStyle.KEEP_FIRST_COLUMN_COMMENT, false);
    style.set(HaxeCodeStyle.REINDENT_MULTILINE_COMMENTS, true);
  }

  private static void applyWrapping(CodeStyleValues style) {
    // wrapping.maxLineLength
    style.set(StandardCodeStyle.RIGHT_MARGIN, HxformatDefaults.MAX_LINE_LENGTH);
    // wrapping.arrayWrap/mapWrap/objectLiteral/methodChain: one item per line
    // when the line exceeds maxLineLength
    style.set(StandardCodeStyle.ARRAY_INITIALIZER_WRAP, WrapType.CHOP_DOWN_IF_LONG);
    style.set(StandardCodeStyle.METHOD_CALL_CHAIN_WRAP, WrapType.CHOP_DOWN_IF_LONG);
    // wrapping.implementsExtends: FillLine, which breaks only past maxLineLength
    style.set(StandardCodeStyle.EXTENDS_LIST_WRAP, WrapType.NORMAL);
    // wrapping.functionSignature: FillLine. The parameters re-pack up to the
    // margin whatever breaks were written (see the joined-line fill below),
    // and a line past the margin breaks where the tool would break it
    style.set(StandardCodeStyle.METHOD_PARAMETERS_WRAP, WrapType.NORMAL);
    // wrapping.callParameter: NoWrap below its item-count and length
    // thresholds, FillLine past the margin, so a line joined by a second
    // reformat breaks again where it overflows. The operator chains use their
    // own split rules instead: a margin wrap on them would let an operand's
    // break win over a chopped method chain
    style.set(StandardCodeStyle.CALL_PARAMETERS_WRAP, WrapType.NORMAL);
    // The formatter wraps these too, but the tool has no rule for them, and a
    // scheme created in the settings is a copy of the selected one, so its
    // values would stay
    style.set(StandardCodeStyle.BINARY_OPERATION_WRAP, WrapType.NONE);
    style.set(StandardCodeStyle.TERNARY_OPERATION_WRAP, WrapType.NONE);
    style.set(StandardCodeStyle.ASSIGNMENT_WRAP, WrapType.NONE);
    // haxe-formatter indents wrapped parameters and arguments (one step for
    // arguments, two for a signature); it never aligns them under the first
    style.set(StandardCodeStyle.ALIGN_MULTILINE_PARAMETERS, false);
    style.set(StandardCodeStyle.ALIGN_MULTILINE_PARAMETERS_IN_CALLS, false);
    // haxe-formatter indents every wrapped operator chain one step from
    // the chain's line (no operand alignment)
    style.set(HaxeCodeStyle.INDENT_WRAPPED_OPERATOR_CHAINS, true);
    // wrapping.opBoolChain / opAddSubChain rule thresholds
    style.set(HaxeCodeStyle.BOOL_CHAIN_SPLIT_LINE_LENGTH, HxformatDefaults.BOOL_CHAIN_LINE_LENGTH);
    style.set(HaxeCodeStyle.BOOL_CHAIN_SPLIT_ITEM_LENGTH, HxformatDefaults.BOOL_CHAIN_ITEM_LENGTH);
    style.set(HaxeCodeStyle.BOOL_CHAIN_SPLIT_ITEM_COUNT, HxformatDefaults.BOOL_CHAIN_ITEM_COUNT);
    style.set(HaxeCodeStyle.BOOL_CHAIN_SPLIT_TOTAL_LENGTH, HxformatDefaults.BOOL_CHAIN_TOTAL_LENGTH);
    style.set(HaxeCodeStyle.ADD_CHAIN_SPLIT_LINE_LENGTH, HxformatDefaults.ADD_CHAIN_LINE_LENGTH);
    style.set(HaxeCodeStyle.ADD_CHAIN_SPLIT_ITEM_LENGTH, HxformatDefaults.ADD_CHAIN_ITEM_LENGTH);
    style.set(HaxeCodeStyle.ADD_CHAIN_SPLIT_ITEM_COUNT, HxformatDefaults.ADD_CHAIN_ITEM_COUNT);
    style.set(HaxeCodeStyle.ADD_CHAIN_SPLIT_TOTAL_LENGTH, HxformatDefaults.ADD_CHAIN_TOTAL_LENGTH);
    // wrapping.callParameter/functionSignature/anonFunctionSignature fillLine
    // re-packs parameters and arguments on the JOINED line: written breaks
    // in a list and around its parens are removed, and only the fill's own
    // breaks remain
    style.set(HaxeCodeStyle.FILL_CALL_ARGUMENTS_ON_JOINED_LINE, true);
    // wrapping.multiVar: lineLength -> onePerLineAfterFirst, preceded by
    // anyItemLength -> fillLine (the length-based JOIN of short multi-vars
    // is not reproduced)
    style.set(HaxeCodeStyle.MULTI_VAR_SPLIT_WIDTH, HxformatDefaults.MULTI_VAR_LINE_LENGTH);
    style.set(HaxeCodeStyle.MULTI_VAR_FILL_ITEM_LENGTH, HxformatDefaults.MULTI_VAR_FILL_ITEM_LENGTH);
    // wrapping.arrayWrap rule thresholds
    style.set(HaxeCodeStyle.ARRAY_KEEP_TOTAL_LENGTH, HxformatDefaults.ARRAY_KEEP_TOTAL_LENGTH);
    style.set(HaxeCodeStyle.ARRAY_FILL_EQUAL_ITEM_LENGTH, HxformatDefaults.ARRAY_FILL_EQUAL_ITEM_LENGTH);
    style.set(HaxeCodeStyle.ARRAY_FILL_EQUAL_ITEM_COUNT, HxformatDefaults.ARRAY_FILL_EQUAL_ITEM_COUNT);
    style.set(HaxeCodeStyle.ARRAY_FILL_ITEM_LENGTH, HxformatDefaults.ARRAY_FILL_ITEM_LENGTH);
    style.set(HaxeCodeStyle.ARRAY_FILL_ITEM_COUNT, HxformatDefaults.ARRAY_FILL_ITEM_COUNT);
    style.set(HaxeCodeStyle.ARRAY_CHOP_ITEM_LENGTH, HxformatDefaults.ARRAY_CHOP_ITEM_LENGTH);
    style.set(HaxeCodeStyle.ARRAY_CHOP_ITEM_COUNT, HxformatDefaults.ARRAY_CHOP_ITEM_COUNT);
    // wrapping.mapWrap rule thresholds
    style.set(HaxeCodeStyle.MAP_KEEP_TOTAL_LENGTH, HxformatDefaults.MAP_KEEP_TOTAL_LENGTH);
    style.set(HaxeCodeStyle.MAP_FILL_EQUAL_ITEM_LENGTH, HxformatDefaults.MAP_FILL_EQUAL_ITEM_LENGTH);
    style.set(HaxeCodeStyle.MAP_FILL_EQUAL_ITEM_COUNT, HxformatDefaults.MAP_FILL_EQUAL_ITEM_COUNT);
    style.set(HaxeCodeStyle.MAP_FILL_ITEM_LENGTH, HxformatDefaults.MAP_FILL_ITEM_LENGTH);
    style.set(HaxeCodeStyle.MAP_FILL_ITEM_COUNT, HxformatDefaults.MAP_FILL_ITEM_COUNT);
    style.set(HaxeCodeStyle.MAP_CHOP_ITEM_LENGTH, HxformatDefaults.MAP_CHOP_ITEM_LENGTH);
    style.set(HaxeCodeStyle.MAP_CHOP_ITEM_COUNT, HxformatDefaults.MAP_CHOP_ITEM_COUNT);
    // wrapping.objectLiteral rule thresholds
    style.set(HaxeCodeStyle.OBJECT_KEEP_ITEM_COUNT, HxformatDefaults.OBJECT_KEEP_ITEM_COUNT);
    style.set(HaxeCodeStyle.OBJECT_CHOP_ITEM_LENGTH, HxformatDefaults.OBJECT_CHOP_ITEM_LENGTH);
    style.set(HaxeCodeStyle.OBJECT_CHOP_TOTAL_LENGTH, HxformatDefaults.OBJECT_CHOP_TOTAL_LENGTH);
    style.set(HaxeCodeStyle.OBJECT_CHOP_ITEM_COUNT, HxformatDefaults.OBJECT_CHOP_ITEM_COUNT);
  }

  private static void applyLineEnds(CodeStyleValues style) {
    // lineEnds.leftCurly=After / rightCurly=Both
    style.set(StandardCodeStyle.BRACE_STYLE, BraceStyle.EndOfLine);
    style.set(StandardCodeStyle.METHOD_BRACE_STYLE, BraceStyle.EndOfLine);
    // lineEnds.emptyCurly=NoBreak ({} collapses)
    style.set(StandardCodeStyle.KEEP_SIMPLE_BLOCKS_IN_ONE_LINE, true);
    style.set(StandardCodeStyle.KEEP_SIMPLE_METHODS_IN_ONE_LINE, true);
    style.set(StandardCodeStyle.KEEP_SIMPLE_LAMBDAS_IN_ONE_LINE, true);
  }

  private static void applySameLine(CodeStyleValues style) {
    // sameLine.ifElse/elseIf/doWhile/tryCatch=Same
    style.set(StandardCodeStyle.ELSE_ON_NEW_LINE, false);
    style.set(StandardCodeStyle.WHILE_ON_NEW_LINE, false);
    style.set(StandardCodeStyle.CATCH_ON_NEW_LINE, false);
    style.set(StandardCodeStyle.SPECIAL_ELSE_IF_TREATMENT, true);
    // sameLine.ifBody/elseBody/forBody/whileBody/doWhileBody/tryBody/
    // catchBody=Next: every non-block statement body breaks onto its own
    // line. The per-construct placements carry the policy; the common flag
    // only mirrors it for the settings UI
    style.set(StandardCodeStyle.KEEP_CONTROL_STATEMENT_IN_ONE_LINE, false);
    style.set(HaxeCodeStyle.IF_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    style.set(HaxeCodeStyle.ELSE_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    style.set(HaxeCodeStyle.FOR_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    style.set(HaxeCodeStyle.WHILE_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    style.set(HaxeCodeStyle.DO_WHILE_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    style.set(HaxeCodeStyle.TRY_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    style.set(HaxeCodeStyle.CATCH_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    // sameLine.caseBody=Next
    style.set(HaxeCodeStyle.CASE_BODY_PLACEMENT, HaxeBodyPlacement.NEXT_LINE);
    // sameLine.expressionIf/expressionTry=Same, expressionCase=Keep
    style.set(HaxeCodeStyle.VALUE_IF_BODY_PLACEMENT, HaxeBodyPlacement.SAME_LINE);
    style.set(HaxeCodeStyle.VALUE_TRY_BODY_PLACEMENT, HaxeBodyPlacement.SAME_LINE);
    style.set(HaxeCodeStyle.VALUE_CASE_BODY_PLACEMENT, HaxeBodyPlacement.KEEP);
    // sameLine.functionBody=Next; anonFunctionBody=Same needs no flag, since
    // anonymous function bodies always stay inline
    style.set(HaxeCodeStyle.FUNCTION_EXPRESSION_BODY_ON_NEXT_LINE, true);
    // sameLine.returnBodySingleLine: a return broken before its value is re-joined
    style.set(HaxeCodeStyle.RETURN_VALUE_ON_SAME_LINE, true);
  }

  private static void applyWhitespace(CodeStyleValues style) {
    // whitespace keyword policies (After) and paren policies (none within)
    style.set(StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_WHILE_PARENTHESES, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_FOR_PARENTHESES, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_SWITCH_PARENTHESES, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_CATCH_PARENTHESES, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_METHOD_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_BEFORE_METHOD_CALL_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_METHOD_CALL_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_METHOD_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_IF_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_WHILE_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_FOR_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_SWITCH_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_CATCH_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_PARENTHESES, false);
    style.set(StandardCodeStyle.SPACE_WITHIN_BRACKETS, false);
    // whitespace.parenConfig.metadataParens=NoSpace
    style.set(HaxeCodeStyle.SPACE_WITHIN_METADATA_PARENTHESES, false);
    // whitespace.binopPolicy=Around (one flag per operator class here)
    style.set(StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_LOGICAL_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_EQUALITY_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_RELATIONAL_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_ADDITIVE_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_MULTIPLICATIVE_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_BITWISE_OPERATORS, true);
    style.set(StandardCodeStyle.SPACE_AROUND_SHIFT_OPERATORS, true);
    // whitespace.ternaryPolicy=Around
    style.set(StandardCodeStyle.SPACE_BEFORE_QUEST, true);
    style.set(StandardCodeStyle.SPACE_AFTER_QUEST, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_COLON, true);
    style.set(StandardCodeStyle.SPACE_AFTER_COLON, true);
    // whitespace.commaPolicy=OnlyAfter
    style.set(StandardCodeStyle.SPACE_BEFORE_COMMA, false);
    style.set(StandardCodeStyle.SPACE_AFTER_COMMA, true);
    style.set(StandardCodeStyle.SPACE_AFTER_COMMA_IN_TYPE_ARGUMENTS, true);
    // whitespace.bracesConfig openingPolicy=Before
    style.set(StandardCodeStyle.SPACE_BEFORE_METHOD_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_IF_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_ELSE_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_DO_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_WHILE_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_FOR_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_SWITCH_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_TRY_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_CATCH_LBRACE, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_ELSE_KEYWORD, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_WHILE_KEYWORD, true);
    style.set(StandardCodeStyle.SPACE_BEFORE_CATCH_KEYWORD, true);
    // whitespace.arrowFunctionsPolicy/functionTypeHaxe4Policy=Around,
    // functionTypeHaxe3Policy=None
    style.set(HaxeCodeStyle.SPACE_AROUND_ARROW, true);
    style.set(HaxeCodeStyle.SPACE_AROUND_FUNCTION_TYPE_ARROW, true);
    style.set(HaxeCodeStyle.SPACE_AROUND_OLD_FUNCTION_TYPE_ARROW, false);
    // whitespace.typeHintColonPolicy=None
    style.set(HaxeCodeStyle.SPACE_BEFORE_TYPE_REFERENCE_COLON, false);
    style.set(HaxeCodeStyle.SPACE_AFTER_TYPE_REFERENCE_COLON, false);
    // whitespace.typeParamOpenPolicy/typeParamClosePolicy=None
    style.set(HaxeCodeStyle.SPACE_WITHIN_TYPE_PARAMETERS, false);
    // whitespace.typeCheckColonPolicy=Around
    style.set(HaxeCodeStyle.SPACE_AROUND_TYPE_CHECK_COLON, true);
    // whitespace.objectFieldColonPolicy=After
    style.set(HaxeCodeStyle.SPACE_BEFORE_OBJECT_FIELD_COLON, false);
    style.set(HaxeCodeStyle.SPACE_AFTER_OBJECT_FIELD_COLON, true);
    // whitespace.formatStringInterpolation=true
    style.set(HaxeCodeStyle.SPACE_WITHIN_STRING_INTERPOLATION, false);
    // whitespace.typeExtensionPolicy=After
    style.set(HaxeCodeStyle.STRUCTURE_EXTENSION_ON_OWN_LINE, true);
    // whitespace.addLineCommentSpace=true: "//text" becomes "// text"
    style.set(HaxeCodeStyle.ADD_LINE_COMMENT_SPACE, true);
  }

  private static void applyEmptyLines(CodeStyleValues style) {
    // emptyLines (the tool's defaults, see HxformatDefaults)
    style.set(StandardCodeStyle.KEEP_LINE_BREAKS, true);
    style.set(StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE, HxformatDefaults.MAX_BLANK_LINES);
    style.set(StandardCodeStyle.KEEP_BLANK_LINES_IN_DECLARATIONS, HxformatDefaults.MAX_BLANK_LINES);
    style.set(StandardCodeStyle.KEEP_BLANK_LINES_BEFORE_RBRACE, HxformatDefaults.BLANK_LINES_AT_BLOCK_EDGES);
    style.set(StandardCodeStyle.BLANK_LINES_AFTER_PACKAGE, HxformatDefaults.BLANK_LINES_AFTER_PACKAGE);
    style.set(StandardCodeStyle.BLANK_LINES_AFTER_IMPORTS, HxformatDefaults.BLANK_LINES_AFTER_IMPORTS);
    // betweenTypes is an exact count: the same value bounds the gap both ways
    style.set(StandardCodeStyle.BLANK_LINES_AROUND_CLASS, HxformatDefaults.BLANK_LINES_BETWEEN_TYPES);
    style.set(HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_TYPES, HxformatDefaults.BLANK_LINES_BETWEEN_TYPES);
    style.set(StandardCodeStyle.BLANK_LINES_AFTER_CLASS_HEADER, HxformatDefaults.BLANK_LINES_BEGIN_TYPE);
    style.set(StandardCodeStyle.BLANK_LINES_AROUND_FIELD, HxformatDefaults.BLANK_LINES_BETWEEN_VARS);
    style.set(StandardCodeStyle.BLANK_LINES_AROUND_METHOD, HxformatDefaults.BLANK_LINES_BETWEEN_FUNCTIONS);
    style.set(StandardCodeStyle.BLANK_LINES_BEFORE_CLASS_END, HxformatDefaults.BLANK_LINES_END_TYPE);
    // classEmptyLines.afterStaticVars/afterPrivateVars: a change of
    // staticness or visibility splits the var block
    style.set(HaxeCodeStyle.BLANK_LINES_BETWEEN_FIELD_GROUPS, HxformatDefaults.BLANK_LINES_BETWEEN_VAR_GROUPS);
    // beforeDocCommentEmptyLines/afterFieldsWithDocComments: a blank line
    // separates a documented field from both neighbors
    style.set(HaxeCodeStyle.BLANK_LINES_BEFORE_FIELD_DOC_COMMENT, HxformatDefaults.BLANK_LINES_AROUND_DOCUMENTED_FIELD);
    style.set(HaxeCodeStyle.BLANK_LINES_AFTER_DOCUMENTED_FIELD, HxformatDefaults.BLANK_LINES_AROUND_DOCUMENTED_FIELD);
    // emptyLines.afterLeftCurly=Remove, beforeBlocks=Remove (the case-body edge)
    style.set(HaxeCodeStyle.KEEP_BLANK_LINES_AFTER_LBRACE, HxformatDefaults.BLANK_LINES_AT_BLOCK_EDGES);
    style.set(HaxeCodeStyle.KEEP_BLANK_LINES_AFTER_CASE_COLON, HxformatDefaults.BLANK_LINES_AT_BLOCK_EDGES);
    // emptyLines.betweenMultilineComments
    style.set(HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_MULTILINE_COMMENTS, HxformatDefaults.BLANK_LINES_BETWEEN_MULTILINE_COMMENTS);
    // emptyLines.importAndUsing.beforeType, betweenSingleLineTypes,
    // importAndUsing.betweenImports, afterFileHeaderComment
    style.set(HaxeCodeStyle.MINIMUM_BLANK_LINES_AFTER_USING, HxformatDefaults.BLANK_LINES_AFTER_IMPORTS);
    style.set(HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_SINGLE_LINE_TYPES, HxformatDefaults.BLANK_LINES_BETWEEN_SINGLE_LINE_TYPES);
    style.set(HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_IMPORTS, HxformatDefaults.BLANK_LINES_BETWEEN_IMPORTS);
    style.set(HaxeCodeStyle.MINIMUM_BLANK_LINES_AFTER_FILE_HEADER, HxformatDefaults.BLANK_LINES_AFTER_FILE_HEADER);
    style.set(HaxeCodeStyle.BLANK_LINES_BETWEEN_IMPORT_GROUPS, 0);
    style.set(HaxeCodeStyle.IMPORT_GROUP_PACKAGE_DEPTH, 1);
  }
}
