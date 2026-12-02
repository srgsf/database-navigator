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

package com.dbn.database.sqlserver;

import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.Nullable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Converts SQL Server estimated execution plans (SET SHOWPLAN_XML ON) into explain plan rows
 * keyed by the plan table column names used by the DBN explain plan model (parent rows first).
 * <p>
 * Each statement of the batch becomes a node (OPERATION = statement type) holding its operator (RelOp) tree.
 */
@NonNls
@UtilityClass
public class SqlServerShowplanParser {

    public static List<Map<String, Object>> parse(List<String> showplanDocuments) throws SQLException {
        List<Element> statements = new ArrayList<>();
        for (String document : showplanDocuments) {
            Element root = parseDocument(document).getDocumentElement();
            collect(root, "StmtSimple", statements);
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        int[] sequence = {0};
        Integer rootId = null;
        if (statements.size() > 1) {
            rootId = ++sequence[0];
            Map<String, Object> batchRow = new LinkedHashMap<>();
            batchRow.put("ID", rootId);
            batchRow.put("OPERATION", "BATCH");
            batchRow.put("DEPTH", BigDecimal.ZERO);
            batchRow.put("POSITION", BigDecimal.ONE);
            rows.add(batchRow);
        }

        int position = 0;
        for (Element statement : statements) {
            int statementId = ++sequence[0];
            int depth = rootId == null ? 0 : 1;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("ID", statementId);
            row.put("PARENT_ID", rootId);
            row.put("OPERATION", nvl(statement.getAttribute("StatementType"), "STATEMENT"));
            row.put("DEPTH", BigDecimal.valueOf(depth));
            row.put("POSITION", BigDecimal.valueOf(++position));
            row.put("COST", decimal(statement, "StatementSubTreeCost"));
            row.put("CARDINALITY", decimal(statement, "StatementEstRows"));
            rows.add(row);

            addOperators(statement, statementId, depth + 1, rows, sequence);
        }
        return rows;
    }

    /**
     * Adds the RelOp elements found below the given element (without crossing nested RelOp boundaries) as children of parentId
     */
    private static void addOperators(Element element, int parentId, int depth, List<Map<String, Object>> rows, int[] sequence) {
        List<Element> operators = new ArrayList<>();
        collectOperators(element, operators);

        int position = 0;
        for (Element operator : operators) {
            int id = ++sequence[0];
            rows.add(createOperatorRow(operator, id, parentId, depth, ++position));
            addOperators(operator, id, depth + 1, rows, sequence);
        }
    }

    private static void collectOperators(Element element, List<Element> operators) {
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element childElement) {
                if (localName(childElement).equals("RelOp")) {
                    operators.add(childElement);
                } else {
                    collectOperators(childElement, operators);
                }
            }
        }
    }

    private static Map<String, Object> createOperatorRow(Element operator, int id, int parentId, int depth, int position) {
        Map<String, Object> row = new LinkedHashMap<>();
        String physicalOp = operator.getAttribute("PhysicalOp");
        String logicalOp = operator.getAttribute("LogicalOp");

        row.put("ID", id);
        row.put("PARENT_ID", parentId);
        row.put("OPERATION", physicalOp);
        row.put("OPTIONS", logicalOp.isEmpty() || logicalOp.equals(physicalOp) ? null : logicalOp);
        row.put("OPTIMIZER", "1".equals(operator.getAttribute("Parallel")) ? "PARALLEL" : null);
        row.put("DEPTH", BigDecimal.valueOf(depth));
        row.put("POSITION", BigDecimal.valueOf(position));
        row.put("COST", decimal(operator, "EstimatedTotalSubtreeCost"));
        row.put("CPU_COST", decimal(operator, "EstimateCPU"));
        row.put("IO_COST", decimal(operator, "EstimateIO"));

        BigDecimal rows = decimal(operator, "EstimateRows");
        BigDecimal rowSize = decimal(operator, "AvgRowSize");
        row.put("CARDINALITY", rows);
        row.put("BYTES", rows == null || rowSize == null ? null : rows.multiply(rowSize).setScale(0, RoundingMode.HALF_UP));

        row.put("ACCESS_PREDICATES", seekPredicates(operator));
        row.put("FILTER_PREDICATES", predicates(operator));
        row.put("PROJECTION", outputList(operator));

        Element object = findOwn(operator, "Object");
        if (object != null) {
            String schema = unquote(object.getAttribute("Schema"));
            String table = unquote(object.getAttribute("Table"));
            String index = unquote(object.getAttribute("Index"));
            boolean indexAccess = index != null && physicalOp.contains("Index") && !physicalOp.startsWith("Table");
            row.put("OBJECT_OWNER", schema);
            row.put("OBJECT_NAME", indexAccess ? index : table);
            row.put("OBJECT_TYPE", indexAccess ? "INDEX" : "TABLE");
        }
        return row;
    }

    @Nullable
    private static String seekPredicates(Element operator) {
        StringJoiner joiner = new StringJoiner(" AND ");
        for (Element seekPredicates : findAllOwn(operator, "SeekPredicates")) {
            List<Element> ranges = new ArrayList<>();
            collect(seekPredicates, "Prefix", ranges);
            collect(seekPredicates, "StartRange", ranges);
            collect(seekPredicates, "EndRange", ranges);
            for (Element range : ranges) {
                List<Element> columns = new ArrayList<>();
                List<Element> expressions = new ArrayList<>();
                collect(range, "ColumnReference", columns);
                collectDirectScalars(range, expressions);
                String operator1 = comparison(range.getAttribute("ScanType"));
                for (int i = 0; i < columns.size(); i++) {
                    String expression = i < expressions.size() ? expressions.get(i).getAttribute("ScalarString") : "?";
                    joiner.add(columnName(columns.get(i)) + " " + operator1 + " " + expression);
                }
            }
        }
        return joiner.length() == 0 ? null : joiner.toString();
    }

    private static void collectDirectScalars(Element range, List<Element> expressions) {
        for (Node child = range.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && localName(element).equals("RangeExpressions")) {
                for (Node scalar = element.getFirstChild(); scalar != null; scalar = scalar.getNextSibling()) {
                    if (scalar instanceof Element scalarElement && localName(scalarElement).equals("ScalarOperator")) {
                        expressions.add(scalarElement);
                    }
                }
            }
        }
    }

    @Nullable
    private static String predicates(Element operator) {
        StringJoiner joiner = new StringJoiner(" AND ");
        for (Element predicate : findAllOwn(operator, "Predicate")) {
            Element scalar = firstChild(predicate, "ScalarOperator");
            if (scalar != null && !scalar.getAttribute("ScalarString").isEmpty()) {
                joiner.add(scalar.getAttribute("ScalarString"));
            }
        }
        return joiner.length() == 0 ? null : joiner.toString();
    }

    @Nullable
    private static String outputList(Element operator) {
        Element outputList = firstChild(operator, "OutputList");
        if (outputList == null) return null;

        StringJoiner joiner = new StringJoiner(", ");
        for (Node child = outputList.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element column && localName(column).equals("ColumnReference")) {
                joiner.add(columnName(column));
            }
        }
        return joiner.length() == 0 ? null : joiner.toString();
    }

    private static String columnName(Element column) {
        String table = column.getAttribute("Alias");
        if (table.isEmpty()) table = column.getAttribute("Table");
        String name = column.getAttribute("Column");
        return table.isEmpty() ? name : table + "." + name;
    }

    private static String comparison(String scanType) {
        return switch (scanType) {
            case "GT" -> ">";
            case "GE" -> ">=";
            case "LT" -> "<";
            case "LE" -> "<=";
            case "NE" -> "<>";
            case "IS" -> "IS";
            case "IS NOT" -> "IS NOT";
            default -> "=";
        };
    }

    /* ------------------------------------------------------------------ DOM helpers */

    /** first descendant with the given name, not crossing nested RelOp elements */
    @Nullable
    private static Element findOwn(Element operator, String name) {
        List<Element> found = findAllOwn(operator, name);
        return found.isEmpty() ? null : found.get(0);
    }

    private static List<Element> findAllOwn(Element operator, String name) {
        List<Element> result = new ArrayList<>();
        findAllOwn(operator, name, result);
        return result;
    }

    private static void findAllOwn(Element element, String name, List<Element> result) {
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element childElement) {
                String childName = localName(childElement);
                if (childName.equals("RelOp")) continue;
                if (childName.equals(name)) {
                    result.add(childElement);
                } else {
                    findAllOwn(childElement, name, result);
                }
            }
        }
    }

    private static void collect(Element element, String name, List<Element> result) {
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element childElement) {
                if (localName(childElement).equals(name)) result.add(childElement);
                collect(childElement, name, result);
            }
        }
    }

    @Nullable
    private static Element firstChild(Element element, String name) {
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element childElement && localName(childElement).equals(name)) return childElement;
        }
        return null;
    }

    private static String localName(Element element) {
        String name = element.getLocalName();
        return name == null ? element.getTagName() : name;
    }

    @Nullable
    private static BigDecimal decimal(Element element, String attribute) {
        String value = element.getAttribute(attribute);
        if (value.isEmpty()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private static String unquote(String identifier) {
        if (identifier == null || identifier.isEmpty()) return null;
        if (identifier.startsWith("[") && identifier.endsWith("]")) {
            return identifier.substring(1, identifier.length() - 1).replace("]]", "]");
        }
        return identifier;
    }

    private static String nvl(String value, String defaultValue) {
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static Document parseDocument(String xml) throws SQLException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new SQLException("Could not parse SQL Server execution plan: " + e.getMessage(), e);
        }
    }
}
