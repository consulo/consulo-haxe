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

import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import consulo.annotation.component.ExtensionImpl;
import consulo.haxe.localize.HaxeCodeStyleBundleLocalize;
import consulo.language.Language;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.LanguageCodeStyleProvider;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.codeStyle.property.StandardCodeStylePages;
import consulo.language.codeStyle.property.StandardIndents;

import java.util.List;

/**
 * @author VISTALL
 * @since 2026-12-28
 */
@ExtensionImpl
public class HaxeCodeStyleProvider implements LanguageCodeStyleProvider {
    @Override
    public Language getLanguage() {
        return HaxeLanguage.INSTANCE;
    }

    @Override
    public void describe(CodeStyleDescription description) {
        description.group(HaxeCodeStyle.GROUP);
        description.fixed(HaxeCodeStyle.DOC_LEADING_ASTERISKS, false);
        description.docComments(HaxeCodeStyle.FORMAT_DOC_COMMENTS, HaxeCodeStyle.DOC_LEADING_ASTERISKS, List.of());

        description.indents(StandardIndents.SMART);
        // the nested bodies of this sample go through every step of the indents
        description.page(StandardCodeStylePages.INDENTS).sample(HaxeCodeStyleBundleLocalize.codestyleBlanklines(), HaxeFileType.INSTANCE);

        describeSpaces(description);
        describeBlankLines(description);
        describeWrapping(description);
        describeWrapRules(description);
        describeImports(description);

        description.page(HaxeCodeStyle.CONDITIONAL_COMPILATION)
            .sample(HaxeCodeStyleBundleLocalize.codestyleConditionalcompilation(), HaxeFileType.INSTANCE)
            .sampleRightMargin(60)
            .add(HaxeCodeStyle.FORMAT_INACTIVE_BRANCHES, HaxeCodeStyle.ALIGN_INACTIVE_CONDITIONAL_BRANCHES);

        description.page(HaxeCodeStyle.HXFORMAT).add(HaxeCodeStyle.USE_PROJECT_HXFORMAT);
    }

    private static void describeSpaces(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.SPACES)
            .sample(HaxeCodeStyleBundleLocalize.codestyleSpaces(), HaxeFileType.INSTANCE)
            .add(
                StandardCodeStyle.SPACE_BEFORE_METHOD_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_METHOD_CALL_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_IF_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_FOR_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_WHILE_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_SWITCH_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_CATCH_PARENTHESES,
                StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_LOGICAL_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_EQUALITY_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_RELATIONAL_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_BITWISE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_ADDITIVE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_MULTIPLICATIVE_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_SHIFT_OPERATORS,
                StandardCodeStyle.SPACE_AROUND_UNARY_OPERATOR,
                HaxeCodeStyle.SPACE_AROUND_ARROW,
                HaxeCodeStyle.SPACE_AROUND_FUNCTION_TYPE_ARROW,
                HaxeCodeStyle.SPACE_AROUND_OLD_FUNCTION_TYPE_ARROW,
                StandardCodeStyle.SPACE_BEFORE_METHOD_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_IF_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_ELSE_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_FOR_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_WHILE_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_DO_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_SWITCH_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_TRY_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_CATCH_LBRACE,
                StandardCodeStyle.SPACE_BEFORE_ELSE_KEYWORD,
                StandardCodeStyle.SPACE_BEFORE_WHILE_KEYWORD,
                StandardCodeStyle.SPACE_BEFORE_CATCH_KEYWORD,
                StandardCodeStyle.SPACE_WITHIN_BRACKETS,
                StandardCodeStyle.SPACE_WITHIN_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_METHOD_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_METHOD_CALL_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_IF_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_FOR_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_WHILE_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_SWITCH_PARENTHESES,
                StandardCodeStyle.SPACE_WITHIN_CATCH_PARENTHESES,
                HaxeCodeStyle.SPACE_WITHIN_TYPE_PARAMETERS,
                HaxeCodeStyle.SPACE_WITHIN_STRING_INTERPOLATION,
                HaxeCodeStyle.SPACE_WITHIN_METADATA_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_QUEST,
                StandardCodeStyle.SPACE_AFTER_QUEST,
                StandardCodeStyle.SPACE_BEFORE_COLON,
                StandardCodeStyle.SPACE_AFTER_COLON,
                StandardCodeStyle.SPACE_AFTER_COMMA_IN_TYPE_ARGUMENTS,
                StandardCodeStyle.SPACE_BEFORE_COMMA,
                StandardCodeStyle.SPACE_AFTER_COMMA,
                HaxeCodeStyle.SPACE_BEFORE_TYPE_REFERENCE_COLON,
                HaxeCodeStyle.SPACE_AFTER_TYPE_REFERENCE_COLON,
                HaxeCodeStyle.SPACE_AROUND_TYPE_CHECK_COLON,
                HaxeCodeStyle.SPACE_BEFORE_OBJECT_FIELD_COLON,
                HaxeCodeStyle.SPACE_AFTER_OBJECT_FIELD_COLON,
                HaxeCodeStyle.ADD_LINE_COMMENT_SPACE
            );
    }

    private static void describeBlankLines(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.BLANK_LINES)
            .sample(HaxeCodeStyleBundleLocalize.codestyleBlanklines(), HaxeFileType.INSTANCE)
            .add(
                StandardCodeStyle.KEEP_BLANK_LINES_IN_DECLARATIONS,
                StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE,
                StandardCodeStyle.KEEP_BLANK_LINES_BEFORE_RBRACE,
                HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_TYPES,
                HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_SINGLE_LINE_TYPES,
                HaxeCodeStyle.KEEP_BLANK_LINES_AFTER_LBRACE,
                HaxeCodeStyle.KEEP_BLANK_LINES_AFTER_CASE_COLON,
                HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_MULTILINE_COMMENTS,
                StandardCodeStyle.BLANK_LINES_AFTER_PACKAGE,
                StandardCodeStyle.BLANK_LINES_AFTER_IMPORTS,
                HaxeCodeStyle.MINIMUM_BLANK_LINES_AFTER_USING,
                HaxeCodeStyle.MINIMUM_BLANK_LINES_AFTER_FILE_HEADER,
                StandardCodeStyle.BLANK_LINES_AROUND_CLASS,
                StandardCodeStyle.BLANK_LINES_AFTER_CLASS_HEADER,
                StandardCodeStyle.BLANK_LINES_BEFORE_CLASS_END,
                StandardCodeStyle.BLANK_LINES_AROUND_FIELD,
                HaxeCodeStyle.BLANK_LINES_BETWEEN_FIELD_GROUPS,
                HaxeCodeStyle.BLANK_LINES_BEFORE_FIELD_DOC_COMMENT,
                HaxeCodeStyle.BLANK_LINES_AFTER_DOCUMENTED_FIELD,
                StandardCodeStyle.BLANK_LINES_AROUND_METHOD
            );
    }

    private static void describeWrapping(CodeStyleDescription description) {
        description.page(StandardCodeStylePages.WRAPPING)
            .sample(HaxeCodeStyleBundleLocalize.codestyleWrapping(), HaxeFileType.INSTANCE)
            .sampleRightMargin(30)
            .add(
                StandardCodeStyle.RIGHT_MARGIN,
                StandardCodeStyle.WRAP_ON_TYPING,
                StandardCodeStyle.KEEP_LINE_BREAKS,
                StandardCodeStyle.KEEP_FIRST_COLUMN_COMMENT,
                StandardCodeStyle.KEEP_CONTROL_STATEMENT_IN_ONE_LINE,
                StandardCodeStyle.KEEP_SIMPLE_BLOCKS_IN_ONE_LINE,
                StandardCodeStyle.KEEP_SIMPLE_METHODS_IN_ONE_LINE,
                StandardCodeStyle.KEEP_SIMPLE_LAMBDAS_IN_ONE_LINE,
                StandardCodeStyle.METHOD_BRACE_STYLE,
                StandardCodeStyle.BRACE_STYLE,
                StandardCodeStyle.EXTENDS_LIST_WRAP,
                StandardCodeStyle.METHOD_PARAMETERS_WRAP,
                StandardCodeStyle.ALIGN_MULTILINE_PARAMETERS,
                StandardCodeStyle.METHOD_PARAMETERS_LPAREN_ON_NEXT_LINE,
                StandardCodeStyle.METHOD_PARAMETERS_RPAREN_ON_NEXT_LINE,
                StandardCodeStyle.CALL_PARAMETERS_WRAP,
                StandardCodeStyle.ALIGN_MULTILINE_PARAMETERS_IN_CALLS,
                StandardCodeStyle.CALL_PARAMETERS_LPAREN_ON_NEXT_LINE,
                StandardCodeStyle.CALL_PARAMETERS_RPAREN_ON_NEXT_LINE,
                StandardCodeStyle.METHOD_CALL_CHAIN_WRAP,
                StandardCodeStyle.ELSE_ON_NEW_LINE,
                StandardCodeStyle.SPECIAL_ELSE_IF_TREATMENT,
                StandardCodeStyle.WHILE_ON_NEW_LINE,
                StandardCodeStyle.CATCH_ON_NEW_LINE,
                StandardCodeStyle.BINARY_OPERATION_WRAP,
                StandardCodeStyle.ALIGN_MULTILINE_BINARY_OPERATION,
                StandardCodeStyle.BINARY_OPERATION_SIGN_ON_NEXT_LINE,
                StandardCodeStyle.PARENTHESES_EXPRESSION_LPAREN_WRAP,
                StandardCodeStyle.PARENTHESES_EXPRESSION_RPAREN_WRAP,
                StandardCodeStyle.ASSIGNMENT_WRAP,
                StandardCodeStyle.PLACE_ASSIGNMENT_SIGN_ON_NEXT_LINE,
                StandardCodeStyle.TERNARY_OPERATION_WRAP,
                StandardCodeStyle.ALIGN_MULTILINE_TERNARY_OPERATION,
                StandardCodeStyle.TERNARY_OPERATION_SIGNS_ON_NEXT_LINE,
                StandardCodeStyle.ARRAY_INITIALIZER_WRAP,
                HaxeCodeStyle.FUNCTION_EXPRESSION_BODY_ON_NEXT_LINE,
                HaxeCodeStyle.STRUCTURE_EXTENSION_ON_OWN_LINE,
                HaxeCodeStyle.RETURN_VALUE_ON_SAME_LINE,
                HaxeCodeStyle.FORMAT_DOC_COMMENTS,
                HaxeCodeStyle.REINDENT_MULTILINE_COMMENTS,
                HaxeCodeStyle.IF_BODY_PLACEMENT,
                HaxeCodeStyle.ELSE_BODY_PLACEMENT,
                HaxeCodeStyle.FOR_BODY_PLACEMENT,
                HaxeCodeStyle.WHILE_BODY_PLACEMENT,
                HaxeCodeStyle.DO_WHILE_BODY_PLACEMENT,
                HaxeCodeStyle.TRY_BODY_PLACEMENT,
                HaxeCodeStyle.CATCH_BODY_PLACEMENT,
                HaxeCodeStyle.CASE_BODY_PLACEMENT,
                HaxeCodeStyle.VALUE_IF_BODY_PLACEMENT,
                HaxeCodeStyle.VALUE_TRY_BODY_PLACEMENT,
                HaxeCodeStyle.VALUE_CASE_BODY_PLACEMENT,
                HaxeCodeStyle.INDENT_WRAPPED_OPERATOR_CHAINS,
                HaxeCodeStyle.FILL_CALL_ARGUMENTS_ON_JOINED_LINE
            );
    }

    private static void describeWrapRules(CodeStyleDescription description) {
        description.page(HaxeCodeStyle.WRAP_RULES)
            .sample(HaxeCodeStyleBundleLocalize.codestyleWraprules(), HaxeFileType.INSTANCE)
            .sampleRightMargin(60)
            .add(
                HaxeCodeStyle.BOOL_CHAIN_SPLIT_LINE_LENGTH,
                HaxeCodeStyle.BOOL_CHAIN_SPLIT_ITEM_LENGTH,
                HaxeCodeStyle.BOOL_CHAIN_SPLIT_ITEM_COUNT,
                HaxeCodeStyle.BOOL_CHAIN_SPLIT_TOTAL_LENGTH,
                HaxeCodeStyle.ADD_CHAIN_SPLIT_LINE_LENGTH,
                HaxeCodeStyle.ADD_CHAIN_SPLIT_ITEM_LENGTH,
                HaxeCodeStyle.ADD_CHAIN_SPLIT_ITEM_COUNT,
                HaxeCodeStyle.ADD_CHAIN_SPLIT_TOTAL_LENGTH,
                HaxeCodeStyle.MULTI_VAR_SPLIT_WIDTH,
                HaxeCodeStyle.MULTI_VAR_FILL_ITEM_LENGTH,
                HaxeCodeStyle.ARRAY_KEEP_TOTAL_LENGTH,
                HaxeCodeStyle.ARRAY_CHOP_ITEM_LENGTH,
                HaxeCodeStyle.ARRAY_CHOP_ITEM_COUNT,
                HaxeCodeStyle.ARRAY_FILL_EQUAL_ITEM_LENGTH,
                HaxeCodeStyle.ARRAY_FILL_EQUAL_ITEM_COUNT,
                HaxeCodeStyle.ARRAY_FILL_ITEM_LENGTH,
                HaxeCodeStyle.ARRAY_FILL_ITEM_COUNT,
                HaxeCodeStyle.MAP_KEEP_TOTAL_LENGTH,
                HaxeCodeStyle.MAP_CHOP_ITEM_LENGTH,
                HaxeCodeStyle.MAP_CHOP_ITEM_COUNT,
                HaxeCodeStyle.MAP_FILL_EQUAL_ITEM_LENGTH,
                HaxeCodeStyle.MAP_FILL_EQUAL_ITEM_COUNT,
                HaxeCodeStyle.MAP_FILL_ITEM_LENGTH,
                HaxeCodeStyle.MAP_FILL_ITEM_COUNT,
                HaxeCodeStyle.OBJECT_KEEP_ITEM_COUNT,
                HaxeCodeStyle.OBJECT_CHOP_ITEM_LENGTH,
                HaxeCodeStyle.OBJECT_CHOP_TOTAL_LENGTH,
                HaxeCodeStyle.OBJECT_CHOP_ITEM_COUNT
            );
    }

    private static void describeImports(CodeStyleDescription description) {
        description.page(HaxeCodeStyle.IMPORTS)
            .sample(HaxeCodeStyleBundleLocalize.codestyleImports(), HaxeFileType.INSTANCE)
            .sampleRightMargin(60)
            .add(
                HaxeCodeStyle.BLANK_LINES_BETWEEN_IMPORT_GROUPS,
                HaxeCodeStyle.IMPORT_GROUP_PACKAGE_DEPTH,
                HaxeCodeStyle.KEEP_BLANK_LINES_BETWEEN_IMPORTS
            );
    }
}
