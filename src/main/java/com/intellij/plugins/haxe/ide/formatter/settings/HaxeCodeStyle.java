/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.ide.formatter.settings;

import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.haxe.localize.HaxeCodeStyleBundleLocalize;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.CodeStyleChoice;
import consulo.language.codeStyle.property.CodeStylePageType;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStylePropertyGroup;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.localize.LocalizeValue;

import java.util.List;

/**
 * The options of the code style only Haxe has.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
public final class HaxeCodeStyle {
    private static final int MAX_BLANK_LINES = 10;
    private static final int MAX_IMPORT_VALUE = 99;
    private static final int MAX_THRESHOLD = 999;

    private static final LocalizeValue AROUND_OPERATORS = StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS.getSection();
    private static final LocalizeValue SPACES_WITHIN = StandardCodeStyle.SPACE_WITHIN_PARENTHESES.getSection();
    private static final LocalizeValue SPACES_OTHER = StandardCodeStyle.SPACE_AFTER_COMMA.getSection();
    private static final LocalizeValue KEEP_BLANK_LINES = StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE.getSection();
    private static final LocalizeValue MINIMUM_BLANK_LINES = StandardCodeStyle.BLANK_LINES_AFTER_PACKAGE.getSection();
    private static final LocalizeValue COMMENTS = StandardCodeStyle.WRAP_COMMENTS.getSection();
    private static final LocalizeValue BODIES = HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodiesGroup();
    private static final LocalizeValue BOOL_CHAINS = HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesBoolTitle();
    private static final LocalizeValue ADD_CHAINS = HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesAddTitle();
    private static final LocalizeValue MULTI_VARS = HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesMultiVarTitle();
    private static final LocalizeValue ARRAYS = HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayTitle();
    private static final LocalizeValue MAPS = HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesMapTitle();
    private static final LocalizeValue OBJECTS = HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesObjectTitle();
    private static final LocalizeValue IMPORT_GROUPS = HaxeCodeStyleBundleLocalize.haxeCodestyleImportsGroupingTitle();
    private static final LocalizeValue INACTIVE_BRANCHES = HaxeCodeStyleBundleLocalize.haxeCodestyleCcInactiveTitle();

    private static final List<CodeStyleChoice<HaxeBodyPlacement>> BODY_PLACEMENTS = List.of(
        new CodeStyleChoice<>(
            HaxeBodyPlacement.DEFAULT,
            "default",
            HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyDefault(),
            List.of("0")
        ),
        new CodeStyleChoice<>(
            HaxeBodyPlacement.NEXT_LINE,
            "next_line",
            HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyNextLine(),
            List.of("1")
        ),
        new CodeStyleChoice<>(
            HaxeBodyPlacement.SAME_LINE,
            "same_line",
            HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodySameLine(),
            List.of("2")
        ),
        new CodeStyleChoice<>(
            HaxeBodyPlacement.KEEP,
            "keep",
            HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyKeep(),
            List.of("3")
        )
    );

    public static final CodeStylePropertyGroup GROUP = CodeStylePropertyGroup.create("HaxeCodeStyleSettings");

    /**
     * The thresholds of the rules which wrap chains of operators, declarations of several variables and literals.
     */
    public static final CodeStylePageType WRAP_RULES =
        new CodeStylePageType("haxe.wrapRules", HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesTabTitle());

    public static final CodeStylePageType IMPORTS =
        new CodeStylePageType("haxe.imports", HaxeCodeStyleBundleLocalize.haxeCodestyleImportsTabTitle());

    /**
     * Options which change the indents, the spaces and the line breaks of inactive branches at once, so they fit no other page.
     */
    public static final CodeStylePageType CONDITIONAL_COMPILATION =
        new CodeStylePageType("haxe.conditionalCompilation", HaxeCodeStyleBundleLocalize.haxeCodestyleCcTabTitle());

    public static final CodeStylePageType HXFORMAT =
        new CodeStylePageType("haxe.hxformat", HaxeCodeStyleBundleLocalize.hxformatPanelTabTitle());

    // spaces

    /**
     * Arrow functions, {@code x -> x}. The three kinds of arrows have their own options, as in haxe-formatter.
     */
    public static final CodeStyleProperty<Boolean> SPACE_AROUND_ARROW = GROUP.bool("SPACE_AROUND_ARROW")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingArrow())
        .section(AROUND_OPERATORS)
        .defaultValue(true)
        .build();

    /**
     * Function types of Haxe 4, {@code (Int) -> Int}.
     */
    public static final CodeStyleProperty<Boolean> SPACE_AROUND_FUNCTION_TYPE_ARROW = GROUP.bool("SPACE_AROUND_FUNCTION_TYPE_ARROW")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingFunctionTypeArrow())
        .section(AROUND_OPERATORS)
        .defaultValue(true)
        .build();

    /**
     * Function types of Haxe 3, {@code Int -> Int}. The hxformat profile has no spaces there.
     */
    public static final CodeStyleProperty<Boolean> SPACE_AROUND_OLD_FUNCTION_TYPE_ARROW =
        GROUP.bool("SPACE_AROUND_OLD_FUNCTION_TYPE_ARROW")
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingOldFunctionTypeArrow())
            .section(AROUND_OPERATORS)
            .defaultValue(true)
            .build();

    public static final CodeStyleProperty<Boolean> SPACE_WITHIN_TYPE_PARAMETERS = GROUP.bool("SPACE_WITHIN_TYPE_PARAMETERS")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingTypeParameters())
        .section(SPACES_WITHIN)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_WITHIN_STRING_INTERPOLATION = GROUP.bool("SPACE_WITHIN_STRING_INTERPOLATION")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingStringInterpolation())
        .section(SPACES_WITHIN)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_WITHIN_METADATA_PARENTHESES = GROUP.bool("SPACE_WITHIN_METADATA_PARENTHESES")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingMetadataParentheses())
        .section(SPACES_WITHIN)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_TYPE_REFERENCE_COLON = GROUP.bool("SPACE_BEFORE_TYPE_REFERENCE_COLON")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingBeforeTypeColon())
        .section(SPACES_OTHER)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_AFTER_TYPE_REFERENCE_COLON = GROUP.bool("SPACE_AFTER_TYPE_REFERENCE_COLON")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingAfterTypeColon())
        .section(SPACES_OTHER)
        .build();

    /**
     * The colon of {@code (expr : Type)} usually has spaces, the one of a type hint has none.
     */
    public static final CodeStyleProperty<Boolean> SPACE_AROUND_TYPE_CHECK_COLON = GROUP.bool("SPACE_AROUND_TYPE_CHECK_COLON")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingTypeCheckColon())
        .section(SPACES_OTHER)
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_BEFORE_OBJECT_FIELD_COLON = GROUP.bool("SPACE_BEFORE_OBJECT_FIELD_COLON")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingBeforeObjectFieldColon())
        .section(SPACES_OTHER)
        .build();

    public static final CodeStyleProperty<Boolean> SPACE_AFTER_OBJECT_FIELD_COLON = GROUP.bool("SPACE_AFTER_OBJECT_FIELD_COLON")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingAfterObjectFieldColon())
        .section(SPACES_OTHER)
        .defaultValue(true)
        .build();

    /**
     * Makes {@code // text} of {@code //text}, hxformat's {@code whitespace.addLineCommentSpace}. Dividers and {@code ///} stay.
     */
    public static final CodeStyleProperty<Boolean> ADD_LINE_COMMENT_SPACE = GROUP.bool("ADD_LINE_COMMENT_SPACE")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleSpacingLineComment())
        .section(SPACES_OTHER)
        .build();

    // blank lines

    /**
     * Between two type declarations, whatever the maximum in the code is. The minimum is
     * {@link StandardCodeStyle#BLANK_LINES_AROUND_CLASS}.
     */
    public static final CodeStyleProperty<Integer> KEEP_BLANK_LINES_BETWEEN_TYPES =
        GROUP.integer("KEEP_BLANK_LINES_BETWEEN_TYPES", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesKeepBetweenTypes())
            .section(KEEP_BLANK_LINES)
            .defaultValue(2)
            .build();

    /**
     * Between adjacent types of one line, {@code interface One {}}. hxformat has 0, which removes them.
     */
    public static final CodeStyleProperty<Integer> KEEP_BLANK_LINES_BETWEEN_SINGLE_LINE_TYPES =
        GROUP.integer("KEEP_BLANK_LINES_BETWEEN_SINGLE_LINE_TYPES", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesBetweenSingleLineTypes())
            .section(KEEP_BLANK_LINES)
            .defaultValue(2)
            .build();

    /**
     * Directly after the brace of a block. The body of a class has exactly {@link StandardCodeStyle#BLANK_LINES_AFTER_CLASS_HEADER}
     * instead.
     */
    public static final CodeStyleProperty<Integer> KEEP_BLANK_LINES_AFTER_LBRACE =
        GROUP.integer("KEEP_BLANK_LINES_AFTER_LBRACE", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesKeepAfterLbrace())
            .section(KEEP_BLANK_LINES)
            .defaultValue(2)
            .build();

    /**
     * Between the colon of a case and its first statement, hxformat's {@code emptyLines.beforeBlocks}. Between the cases the maximum in
     * the code counts.
     */
    public static final CodeStyleProperty<Integer> KEEP_BLANK_LINES_AFTER_CASE_COLON =
        GROUP.integer("KEEP_BLANK_LINES_AFTER_CASE_COLON", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesKeepAfterCaseColon())
            .section(KEEP_BLANK_LINES)
            .defaultValue(2)
            .build();

    /**
     * Between two block comments which stand on their own lines, hxformat's {@code emptyLines.betweenMultilineComments}.
     */
    public static final CodeStyleProperty<Integer> KEEP_BLANK_LINES_BETWEEN_MULTILINE_COMMENTS =
        GROUP.integer("KEEP_BLANK_LINES_BETWEEN_MULTILINE_COMMENTS", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesKeepBetweenMultilineComments())
            .section(KEEP_BLANK_LINES)
            .defaultValue(2)
            .build();

    public static final CodeStyleProperty<Integer> MINIMUM_BLANK_LINES_AFTER_USING =
        GROUP.integer("MINIMUM_BLANK_LINES_AFTER_USING", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesAfterUsing())
            .section(MINIMUM_BLANK_LINES)
            .defaultValue(1)
            .build();

    /**
     * After a block comment which opens the file. 0 keeps what is written.
     */
    public static final CodeStyleProperty<Integer> MINIMUM_BLANK_LINES_AFTER_FILE_HEADER =
        GROUP.integer("MINIMUM_BLANK_LINES_AFTER_FILE_HEADER", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesAfterFileHeader())
            .section(MINIMUM_BLANK_LINES)
            .build();

    /**
     * Where the variables change from static to instance or from public to private, hxformat's {@code classEmptyLines.afterStaticVars} and
     * {@code afterPrivateVars}. 0 leaves it to {@link StandardCodeStyle#BLANK_LINES_AROUND_FIELD}.
     */
    public static final CodeStyleProperty<Integer> BLANK_LINES_BETWEEN_FIELD_GROUPS =
        GROUP.integer("BLANK_LINES_BETWEEN_FIELD_GROUPS", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesBetweenFieldGroups())
            .section(MINIMUM_BLANK_LINES)
            .build();

    /**
     * hxformat's {@code beforeDocCommentEmptyLines}. 0 keeps what is written.
     */
    public static final CodeStyleProperty<Integer> BLANK_LINES_BEFORE_FIELD_DOC_COMMENT =
        GROUP.integer("BLANK_LINES_BEFORE_FIELD_DOC_COMMENT", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesBeforeFieldDoc())
            .section(MINIMUM_BLANK_LINES)
            .build();

    /**
     * hxformat's {@code afterFieldsWithDocComments}. 0 keeps what is written.
     */
    public static final CodeStyleProperty<Integer> BLANK_LINES_AFTER_DOCUMENTED_FIELD =
        GROUP.integer("BLANK_LINES_AFTER_DOCUMENTED_FIELD", 0, MAX_BLANK_LINES)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleBlankLinesAfterDocumentedField())
            .section(MINIMUM_BLANK_LINES)
            .build();

    // wrapping

    /**
     * The body of a named function which is not a block, {@code function f() return x;}. The ones of anonymous and arrow functions always
     * stay on the line.
     */
    public static final CodeStyleProperty<Boolean> FUNCTION_EXPRESSION_BODY_ON_NEXT_LINE =
        GROUP.bool("FUNCTION_EXPRESSION_BODY_ON_NEXT_LINE")
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingExpressionBodyOnNextLine())
            .section(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingExpressionBodyGroup())
            .build();

    /**
     * {@code > Base} stays on the line of the brace in a body of one line and gets its own line in another one. Off keeps what is written.
     */
    public static final CodeStyleProperty<Boolean> STRUCTURE_EXTENSION_ON_OWN_LINE = GROUP.bool("STRUCTURE_EXTENSION_ON_OWN_LINE")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingStructureExtensionOwnLine())
        .section(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingStructureExtensionGroup())
        .build();

    /**
     * Joins a value with the {@code return} before it. Off keeps the line break.
     */
    public static final CodeStyleProperty<Boolean> RETURN_VALUE_ON_SAME_LINE = GROUP.bool("RETURN_VALUE_ON_SAME_LINE")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingReturnValueSameLine())
        .section(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingReturnGroup())
        .build();

    public static final CodeStyleProperty<Boolean> FORMAT_DOC_COMMENTS = GROUP.bool("FORMAT_DOC_COMMENTS")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingFormatDocComments())
        .section(COMMENTS)
        .defaultValue(true)
        .build();

    /**
     * Documentation is Markdown, so its lines never start with an asterisk. Always {@code false}, the platform asks for it.
     */
    public static final CodeStyleProperty<Boolean> DOC_LEADING_ASTERISKS = GROUP.bool("DOC_LEADING_ASTERISKS").build();

    /**
     * Indents the lines of a plain block comment as hxformat does: the common indent goes, the lines are one level deeper than the comment,
     * and leading asterisks are aligned. A comment in the first column stays while
     * {@link StandardCodeStyle#KEEP_FIRST_COLUMN_COMMENT} keeps it there.
     */
    public static final CodeStyleProperty<Boolean> REINDENT_MULTILINE_COMMENTS = GROUP.bool("REINDENT_MULTILINE_COMMENTS")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingReindentMultilineComments())
        .section(COMMENTS)
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<HaxeBodyPlacement> IF_BODY_PLACEMENT =
        bodyPlacement("IF_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyIf()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> ELSE_BODY_PLACEMENT =
        bodyPlacement("ELSE_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyElse()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> FOR_BODY_PLACEMENT =
        bodyPlacement("FOR_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyFor()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> WHILE_BODY_PLACEMENT =
        bodyPlacement("WHILE_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyWhile()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> DO_WHILE_BODY_PLACEMENT =
        bodyPlacement("DO_WHILE_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyDoWhile()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> TRY_BODY_PLACEMENT =
        bodyPlacement("TRY_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyTry()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> CATCH_BODY_PLACEMENT =
        bodyPlacement("CATCH_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyCatch()).build();

    public static final CodeStyleProperty<HaxeBodyPlacement> CASE_BODY_PLACEMENT =
        bodyPlacement("CASE_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyCase())
            .defaultValue(HaxeBodyPlacement.KEEP)
            .build();

    /**
     * An {@code if} which is a value, {@code var x = if (c) a else b;}, hxformat's {@code sameLine.expressionIf}. On the same line the
     * condition, the bodies and the keywords are joined, kept they break exactly where the source does, and on the next line the options of
     * the statement count.
     */
    public static final CodeStyleProperty<HaxeBodyPlacement> VALUE_IF_BODY_PLACEMENT =
        bodyPlacement("VALUE_IF_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyValueIf())
            .defaultValue(HaxeBodyPlacement.KEEP)
            .build();

    /**
     * A {@code try} which is a value, like {@link #VALUE_IF_BODY_PLACEMENT}.
     */
    public static final CodeStyleProperty<HaxeBodyPlacement> VALUE_TRY_BODY_PLACEMENT =
        bodyPlacement("VALUE_TRY_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyValueTry())
            .defaultValue(HaxeBodyPlacement.KEEP)
            .build();

    /**
     * The cases of a {@code switch} which is a value, hxformat's {@code sameLine.expressionCase}.
     */
    public static final CodeStyleProperty<HaxeBodyPlacement> VALUE_CASE_BODY_PLACEMENT =
        bodyPlacement("VALUE_CASE_BODY_PLACEMENT", HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingBodyValueCase())
            .defaultValue(HaxeBodyPlacement.KEEP)
            .build();

    /**
     * Wrapped chains of {@code && ||} and {@code + -} go on one step from the line they start on, as in haxe-formatter. Off aligns them.
     */
    public static final CodeStyleProperty<Boolean> INDENT_WRAPPED_OPERATOR_CHAINS = GROUP.bool("INDENT_WRAPPED_OPERATOR_CHAINS")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingChainsIndent())
        .section(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingChainsGroup())
        .build();

    /**
     * Arguments and parameters fill the joined line like {@code fillLine} of hxformat: written breaks are removed, and an argument which
     * reaches the margin starts a new line. Off keeps the breaks and leaves the wrapping to the platform.
     */
    public static final CodeStyleProperty<Boolean> FILL_CALL_ARGUMENTS_ON_JOINED_LINE = GROUP.bool("FILL_CALL_ARGUMENTS_ON_JOINED_LINE")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingArgumentsFillJoined())
        .section(HaxeCodeStyleBundleLocalize.haxeCodestyleWrappingArgumentsGroup())
        .build();

    // The rules of wrapping.opBoolChain and wrapping.opAddSubChain, see HaxeOperatorChainRules. When the joined line reaches
    // LINE_LENGTH the chain breaks before every operator if an operand reaches ITEM_LENGTH, and else only where the line is too
    // long. A line which fits breaks before every operator from ITEM_COUNT operands on, if they total more than TOTAL_LENGTH. 0
    // removes the rule, and with all four at 0 the chain stays as it is written.

    public static final CodeStyleProperty<Integer> BOOL_CHAIN_SPLIT_LINE_LENGTH =
        threshold("BOOL_CHAIN_SPLIT_LINE_LENGTH", BOOL_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainLineLength());

    public static final CodeStyleProperty<Integer> BOOL_CHAIN_SPLIT_ITEM_LENGTH =
        threshold("BOOL_CHAIN_SPLIT_ITEM_LENGTH", BOOL_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainItemLength());

    public static final CodeStyleProperty<Integer> BOOL_CHAIN_SPLIT_ITEM_COUNT =
        threshold("BOOL_CHAIN_SPLIT_ITEM_COUNT", BOOL_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainItemCount());

    public static final CodeStyleProperty<Integer> BOOL_CHAIN_SPLIT_TOTAL_LENGTH =
        threshold("BOOL_CHAIN_SPLIT_TOTAL_LENGTH", BOOL_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainTotalLength());

    public static final CodeStyleProperty<Integer> ADD_CHAIN_SPLIT_LINE_LENGTH =
        threshold("ADD_CHAIN_SPLIT_LINE_LENGTH", ADD_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainLineLength());

    public static final CodeStyleProperty<Integer> ADD_CHAIN_SPLIT_ITEM_LENGTH =
        threshold("ADD_CHAIN_SPLIT_ITEM_LENGTH", ADD_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainItemLength());

    public static final CodeStyleProperty<Integer> ADD_CHAIN_SPLIT_ITEM_COUNT =
        threshold("ADD_CHAIN_SPLIT_ITEM_COUNT", ADD_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainItemCount());

    public static final CodeStyleProperty<Integer> ADD_CHAIN_SPLIT_TOTAL_LENGTH =
        threshold("ADD_CHAIN_SPLIT_TOTAL_LENGTH", ADD_CHAINS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesChainTotalLength());

    /**
     * A joined declaration of several variables which reaches this column gets a line for each one, hxformat's {@code wrapping.multiVar}.
     * 0 keeps what is written.
     */
    public static final CodeStyleProperty<Integer> MULTI_VAR_SPLIT_WIDTH =
        threshold("MULTI_VAR_SPLIT_WIDTH", MULTI_VARS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesMultiVarSplitWidth());

    /**
     * With a variable which is not longer than this the declaration fills the line instead, this rule of the tool comes first.
     */
    public static final CodeStyleProperty<Integer> MULTI_VAR_FILL_ITEM_LENGTH =
        threshold("MULTI_VAR_FILL_ITEM_LENGTH", MULTI_VARS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesMultiVarFillItem());

    // The rules of wrapping.arrayWrap and wrapping.mapWrap, see HaxeLiteralItemRules. Items which total at most KEEP_TOTAL_LENGTH
    // stay on one line. They fill the line after a leading break when there are at least FILL_EQUAL_ITEM_COUNT of one length up to
    // FILL_EQUAL_ITEM_LENGTH, or at least FILL_ITEM_COUNT of at most FILL_ITEM_LENGTH. From CHOP_ITEM_COUNT items on, or when one
    // reaches CHOP_ITEM_LENGTH, every item gets its own line. 0 removes the rule, and with all seven at 0 only the wrap of the
    // array counts.

    public static final CodeStyleProperty<Integer> ARRAY_KEEP_TOTAL_LENGTH =
        threshold("ARRAY_KEEP_TOTAL_LENGTH", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayKeepTotal());

    public static final CodeStyleProperty<Integer> ARRAY_CHOP_ITEM_LENGTH =
        threshold("ARRAY_CHOP_ITEM_LENGTH", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayChopItemLength());

    public static final CodeStyleProperty<Integer> ARRAY_CHOP_ITEM_COUNT =
        threshold("ARRAY_CHOP_ITEM_COUNT", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayChopItemCount());

    public static final CodeStyleProperty<Integer> ARRAY_FILL_EQUAL_ITEM_LENGTH =
        threshold("ARRAY_FILL_EQUAL_ITEM_LENGTH", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillEqualItemLength());

    public static final CodeStyleProperty<Integer> ARRAY_FILL_EQUAL_ITEM_COUNT =
        threshold("ARRAY_FILL_EQUAL_ITEM_COUNT", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillEqualItemCount());

    public static final CodeStyleProperty<Integer> ARRAY_FILL_ITEM_LENGTH =
        threshold("ARRAY_FILL_ITEM_LENGTH", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillItemLength());

    public static final CodeStyleProperty<Integer> ARRAY_FILL_ITEM_COUNT =
        threshold("ARRAY_FILL_ITEM_COUNT", ARRAYS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillItemCount());

    public static final CodeStyleProperty<Integer> MAP_KEEP_TOTAL_LENGTH =
        threshold("MAP_KEEP_TOTAL_LENGTH", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayKeepTotal());

    public static final CodeStyleProperty<Integer> MAP_CHOP_ITEM_LENGTH =
        threshold("MAP_CHOP_ITEM_LENGTH", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayChopItemLength());

    public static final CodeStyleProperty<Integer> MAP_CHOP_ITEM_COUNT =
        threshold("MAP_CHOP_ITEM_COUNT", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayChopItemCount());

    public static final CodeStyleProperty<Integer> MAP_FILL_EQUAL_ITEM_LENGTH =
        threshold("MAP_FILL_EQUAL_ITEM_LENGTH", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillEqualItemLength());

    public static final CodeStyleProperty<Integer> MAP_FILL_EQUAL_ITEM_COUNT =
        threshold("MAP_FILL_EQUAL_ITEM_COUNT", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillEqualItemCount());

    public static final CodeStyleProperty<Integer> MAP_FILL_ITEM_LENGTH =
        threshold("MAP_FILL_ITEM_LENGTH", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillItemLength());

    public static final CodeStyleProperty<Integer> MAP_FILL_ITEM_COUNT =
        threshold("MAP_FILL_ITEM_COUNT", MAPS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesArrayFillItemCount());

    // The rules of wrapping.objectLiteral. An object written on several lines gets a line for every field. Up to KEEP_ITEM_COUNT
    // fields stay on a line which fits. From CHOP_ITEM_COUNT fields on, when one reaches CHOP_ITEM_LENGTH or all of them
    // CHOP_TOTAL_LENGTH, every field gets its own line. 0 removes the rule, and with all four at 0 only the wrap of the array
    // counts.

    public static final CodeStyleProperty<Integer> OBJECT_KEEP_ITEM_COUNT =
        threshold("OBJECT_KEEP_ITEM_COUNT", OBJECTS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesObjectKeepItemCount());

    public static final CodeStyleProperty<Integer> OBJECT_CHOP_ITEM_LENGTH =
        threshold("OBJECT_CHOP_ITEM_LENGTH", OBJECTS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesObjectChopItemLength());

    public static final CodeStyleProperty<Integer> OBJECT_CHOP_TOTAL_LENGTH =
        threshold("OBJECT_CHOP_TOTAL_LENGTH", OBJECTS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesObjectChopTotalLength());

    public static final CodeStyleProperty<Integer> OBJECT_CHOP_ITEM_COUNT =
        threshold("OBJECT_CHOP_ITEM_COUNT", OBJECTS, HaxeCodeStyleBundleLocalize.haxeCodestyleWraprulesObjectChopItemCount());

    // imports

    /**
     * 0 turns the groups off, then {@link #KEEP_BLANK_LINES_BETWEEN_IMPORTS} counts. Else there are exactly this many blank lines between
     * imports which differ in their first packages, and none within a group.
     */
    public static final CodeStyleProperty<Integer> BLANK_LINES_BETWEEN_IMPORT_GROUPS =
        GROUP.integer("BLANK_LINES_BETWEEN_IMPORT_GROUPS", 0, MAX_IMPORT_VALUE)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleImportsGroupingBlanks())
            .section(IMPORT_GROUPS)
            .build();

    /**
     * How many packages the imports of a group have in common.
     */
    public static final CodeStyleProperty<Integer> IMPORT_GROUP_PACKAGE_DEPTH =
        GROUP.integer("IMPORT_GROUP_PACKAGE_DEPTH", 1, MAX_IMPORT_VALUE)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleImportsGroupingDepth())
            .section(IMPORT_GROUPS)
            .build();

    /**
     * Among the imports and usings, 0 makes them one block.
     */
    public static final CodeStyleProperty<Integer> KEEP_BLANK_LINES_BETWEEN_IMPORTS =
        GROUP.integer("KEEP_BLANK_LINES_BETWEEN_IMPORTS", 0, MAX_IMPORT_VALUE)
            .title(HaxeCodeStyleBundleLocalize.haxeCodestyleImportsKeepBetween())
            .section(KEEP_BLANK_LINES)
            .defaultValue(2)
            .build();

    // conditional compilation

    public static final CodeStyleProperty<Boolean> FORMAT_INACTIVE_BRANCHES = GROUP.bool("FORMAT_INACTIVE_BRANCHES")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleCcFormatInactive())
        .section(INACTIVE_BRANCHES)
        .defaultValue(true)
        .build();

    /**
     * Moves every inactive branch which is not formatted (one which can't be parsed, or all of them without
     * {@link #FORMAT_INACTIVE_BRANCHES}) as a whole to the indent of its directive. Off by default, because the statements in it keep their
     * indents to each other, right or wrong.
     */
    public static final CodeStyleProperty<Boolean> ALIGN_INACTIVE_CONDITIONAL_BRANCHES = GROUP.bool("ALIGN_INACTIVE_CONDITIONAL_BRANCHES")
        .title(HaxeCodeStyleBundleLocalize.haxeCodestyleCcAlignInactive())
        .section(INACTIVE_BRANCHES)
        .build();

    // hxformat

    /**
     * A file with a {@code hxformat.json} in its folder or above is formatted by it and not by the scheme.
     */
    public static final CodeStyleProperty<Boolean> USE_PROJECT_HXFORMAT = GROUP.bool("USE_PROJECT_HXFORMAT")
        .title(HaxeCodeStyleBundleLocalize.hxformatPanelUseProjectConfig())
        .defaultValue(true)
        .build();

    private HaxeCodeStyle() {
    }

    public static CodeStyleValues of(CodeStyleSettings settings) {
        return settings.getValues(HaxeLanguage.INSTANCE);
    }

    private static CodeStyleProperty.Builder<HaxeBodyPlacement> bodyPlacement(String name, LocalizeValue title) {
        return GROUP.choice(name, BODY_PLACEMENTS).title(title).section(BODIES);
    }

    private static CodeStyleProperty<Integer> threshold(String name, LocalizeValue section, LocalizeValue title) {
        return GROUP.integer(name, 0, MAX_THRESHOLD).title(title).section(section).build();
    }
}
