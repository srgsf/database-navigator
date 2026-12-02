/*
 * Copyright 2026 Oracle and/or its affiliates
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.dbn.language.sql.dialect.sqlserver;

import com.dbn.language.common.DBLanguageDialect;
import com.dbn.language.common.DBLanguageDialectIdentifier;
import com.dbn.language.common.DBLanguageParser;
import com.dbn.language.common.element.ElementType;
import com.dbn.language.common.element.util.ElementTypeAttribute;
import com.intellij.lang.ASTNode;
import com.intellij.lang.ParserDefinition;
import com.intellij.lang.impl.PsiBuilderImpl;
import com.intellij.lexer.Lexer;
import com.intellij.psi.TokenType;
import com.intellij.psi.impl.source.CharTableImpl;
import com.intellij.psi.tree.IElementType;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses T-SQL text with the SQL Server dialect outside an IDE and reports the parse outcome.
 */
final class TSqlParserTestSupport {
    private TSqlParserTestSupport() {}

    record ParseResult(ASTNode root, List<String> errors, List<String> statements) {
        boolean clean() {
            return errors.isEmpty();
        }
    }

    static List<String> tokens(DBLanguageDialectIdentifier dialectId, String text) {
        DBLanguageDialect dialect = DBLanguageDialect.get(dialectId);
        Lexer lexer = dialect.getParserDefinition().createLexer(null);
        lexer.start(text);
        List<String> tokens = new ArrayList<>();
        while (lexer.getTokenType() != null) {
            IElementType type = lexer.getTokenType();
            String token = text.substring(lexer.getTokenStart(), lexer.getTokenEnd());
            if (!token.isBlank()) tokens.add(type + ":" + token);
            lexer.advance();
        }
        return tokens;
    }

    static ParseResult parse(DBLanguageDialectIdentifier dialectId, String text) {
        DBLanguageDialect dialect = DBLanguageDialect.get(dialectId);
        ParserDefinition parserDefinition = dialect.getParserDefinition();
        Lexer lexer = parserDefinition.createLexer(null);
        PsiBuilderImpl builder = new PsiBuilderImpl(null, null, parserDefinition, lexer, new CharTableImpl(), text, null, null);
        DBLanguageParser parser = (DBLanguageParser) parserDefinition.createParser(null);
        ASTNode root = parser.parse(parserDefinition.getFileNodeType(), builder);

        List<String> errors = new ArrayList<>();
        List<String> statements = new ArrayList<>();
        collect(root, errors, statements);
        return new ParseResult(root, errors, statements);
    }

    private static void collect(ASTNode node, List<String> errors, List<String> statements) {
        IElementType type = node.getElementType();
        if (type == TokenType.ERROR_ELEMENT) {
            errors.add("error at " + node.getStartOffset() + ": '" + node.getText() + "'");
        }
        String typeName = String.valueOf(type);
        if (typeName.endsWith("_statement") || typeName.equals("query_expression")) {
            statements.add(typeName);
        }
        for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            collect(child, errors, statements);
        }
    }

    /**
     * Mirrors ExecutablePsiElement.getSpecificElementType(): for every top level sql_statement,
     * the id of the first descendant element type flagged SPECIFIC, and whether it is a QUERY.
     */
    static List<String> specificStatementTypes(ASTNode root) {
        List<String> result = new ArrayList<>();
        collectStatements(root, result);
        return result;
    }

    private static void collectStatements(ASTNode node, List<String> result) {
        if ("sql_statement".equals(String.valueOf(node.getElementType()))) {
            ElementType specific = findSpecific(node);
            result.add(specific == null ? "none" : specific.getId() + (specific.is(ElementTypeAttribute.QUERY) ? ":QUERY" : ""));
            return;
        }
        for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            collectStatements(child, result);
        }
    }

    private static ElementType findSpecific(ASTNode node) {
        for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            if (child.getElementType() instanceof ElementType elementType && elementType.is(ElementTypeAttribute.SPECIFIC)) {
                return elementType;
            }
            ElementType nested = findSpecific(child);
            if (nested != null) return nested;
        }
        return null;
    }

    static String dump(ASTNode node) {
        StringBuilder builder = new StringBuilder();
        dump(node, 0, builder);
        return builder.toString();
    }

    private static void dump(ASTNode node, int depth, StringBuilder builder) {
        builder.append("  ".repeat(depth)).append(node.getElementType());
        if (node.getFirstChildNode() == null) builder.append(" '").append(node.getText()).append("'");
        builder.append('\n');
        for (ASTNode child = node.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            dump(child, depth + 1, builder);
        }
    }
}
