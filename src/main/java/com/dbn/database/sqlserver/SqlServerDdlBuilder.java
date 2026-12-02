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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * Builds CREATE statements for SQL Server objects from catalog rows
 * (see the "ddl-*" statements in sqlserver_ddl_interface.xml).
 * SQL Server has no server side DDL generator (like DBMS_METADATA or SHOW CREATE), the DDL is therefore reconstructed.
 */
@NonNls
@UtilityClass
public class SqlServerDdlBuilder {
    private static final String INDENT = "    ";

    public static String createTable(
            String schema,
            String table,
            List<Map<String, Object>> columns,
            List<Map<String, Object>> keys,
            List<Map<String, Object>> foreignKeys,
            List<Map<String, Object>> checks,
            List<Map<String, Object>> indexes) {

        List<String> elements = new ArrayList<>();
        for (Map<String, Object> column : columns) {
            elements.add(columnDefinition(column));
        }

        for (List<Map<String, Object>> key : group(keys, "CONSTRAINT_NAME")) {
            Map<String, Object> first = key.get(0);
            String type = "PK".equals(str(first, "CONSTRAINT_TYPE")) ? "primary key" : "unique";
            elements.add("constraint " + quote(str(first, "CONSTRAINT_NAME")) + " " + type + " " +
                    str(first, "INDEX_TYPE").toLowerCase() + " (" + indexColumns(key) + ")");
        }

        for (List<Map<String, Object>> foreignKey : group(foreignKeys, "CONSTRAINT_NAME")) {
            Map<String, Object> first = foreignKey.get(0);
            StringJoiner columnsJoiner = new StringJoiner(", ");
            StringJoiner referencedJoiner = new StringJoiner(", ");
            for (Map<String, Object> row : foreignKey) {
                columnsJoiner.add(quote(str(row, "COLUMN_NAME")));
                referencedJoiner.add(quote(str(row, "REF_COLUMN")));
            }
            StringBuilder definition = new StringBuilder();
            definition.append("constraint ").append(quote(str(first, "CONSTRAINT_NAME")))
                    .append(" foreign key (").append(columnsJoiner).append(")")
                    .append(" references ").append(quote(str(first, "REF_SCHEMA"))).append('.').append(quote(str(first, "REF_TABLE")))
                    .append(" (").append(referencedJoiner).append(")");
            appendReferentialAction(definition, "delete", str(first, "ON_DELETE"));
            appendReferentialAction(definition, "update", str(first, "ON_UPDATE"));
            if (bool(first, "IS_NOT_FOR_REPLICATION")) definition.append(" not for replication");
            elements.add(definition.toString());
        }

        for (Map<String, Object> check : checks) {
            elements.add("constraint " + quote(str(check, "CONSTRAINT_NAME")) + " check" +
                    (bool(check, "IS_NOT_FOR_REPLICATION") ? " not for replication " : " ") + str(check, "DEFINITION"));
        }

        StringBuilder ddl = new StringBuilder();
        ddl.append("create table ").append(quote(schema)).append('.').append(quote(table)).append(" (\n");
        ddl.append(INDENT).append(String.join(",\n" + INDENT, elements)).append("\n);\n");

        // disabled constraints are created enabled - restore their state
        for (List<Map<String, Object>> foreignKey : group(foreignKeys, "CONSTRAINT_NAME")) {
            appendDisabledConstraint(ddl, schema, table, foreignKey.get(0));
        }
        for (Map<String, Object> check : checks) {
            appendDisabledConstraint(ddl, schema, table, check);
        }

        for (List<Map<String, Object>> index : group(indexes, "INDEX_NAME")) {
            ddl.append('\n').append(createIndex(index));
        }
        return ddl.toString();
    }

    public static String createIndex(List<Map<String, Object>> indexRows) {
        Map<String, Object> first = indexRows.get(0);
        List<Map<String, Object>> keyColumns = new ArrayList<>();
        StringJoiner included = new StringJoiner(", ");
        for (Map<String, Object> row : indexRows) {
            if (bool(row, "IS_INCLUDED")) {
                included.add(quote(str(row, "COLUMN_NAME")));
            } else {
                keyColumns.add(row);
            }
        }

        StringBuilder ddl = new StringBuilder("create ");
        if (bool(first, "IS_UNIQUE")) ddl.append("unique ");
        ddl.append(str(first, "INDEX_TYPE").toLowerCase()).append(" index ").append(quote(str(first, "INDEX_NAME")))
                .append(" on ").append(quote(str(first, "TABLE_SCHEMA"))).append('.').append(quote(str(first, "TABLE_NAME")))
                .append(" (").append(indexColumns(keyColumns)).append(")");
        if (included.length() > 0) ddl.append(" include (").append(included).append(")");
        String filter = str(first, "FILTER_DEFINITION");
        if (filter != null) ddl.append(" where ").append(filter);
        return ddl.append(";\n").toString();
    }

    public static String createSequence(String schema, String name, Map<String, Object> row) {
        StringBuilder ddl = new StringBuilder();
        ddl.append("create sequence ").append(quote(schema)).append('.').append(quote(name)).append('\n');
        ddl.append(INDENT).append("as ").append(str(row, "TYPE_NAME")).append('\n');
        ddl.append(INDENT).append("start with ").append(str(row, "START_VALUE")).append('\n');
        ddl.append(INDENT).append("increment by ").append(str(row, "INCREMENT")).append('\n');
        ddl.append(INDENT).append("minvalue ").append(str(row, "MINIMUM_VALUE")).append('\n');
        ddl.append(INDENT).append("maxvalue ").append(str(row, "MAXIMUM_VALUE")).append('\n');
        ddl.append(INDENT).append(bool(row, "IS_CYCLING") ? "cycle" : "no cycle").append('\n');
        ddl.append(INDENT);
        if (!bool(row, "IS_CACHED")) {
            ddl.append("no cache");
        } else {
            String cacheSize = str(row, "CACHE_SIZE");
            ddl.append("cache").append(cacheSize == null ? "" : " " + cacheSize);
        }
        return ddl.append(";\n").toString();
    }

    public static String createSynonym(String schema, String name, String baseObjectName) {
        return "create synonym " + quote(schema) + "." + quote(name) + " for " + baseObjectName + ";\n";
    }

    static String columnDefinition(Map<String, Object> column) {
        StringBuilder definition = new StringBuilder(quote(str(column, "COLUMN_NAME")));
        String computed = str(column, "COMPUTED_DEFINITION");
        if (computed != null) {
            definition.append(" as ").append(computed);
            if (bool(column, "IS_PERSISTED")) definition.append(" persisted");
            return definition.toString();
        }

        definition.append(' ').append(dataType(column));
        if (bool(column, "IS_SPARSE")) definition.append(" sparse");

        String collation = str(column, "COLLATION_NAME");
        if (collation != null && !Objects.equals(collation, str(column, "DB_COLLATION"))) {
            definition.append(" collate ").append(collation);
        }
        if (bool(column, "IS_IDENTITY")) {
            definition.append(" identity(").append(str(column, "IDENTITY_SEED")).append(", ").append(str(column, "IDENTITY_INCREMENT")).append(")");
        }
        if (bool(column, "IS_ROWGUIDCOL")) definition.append(" rowguidcol");
        definition.append(bool(column, "IS_NULLABLE") ? " null" : " not null");

        String defaultDefinition = str(column, "DEFAULT_DEFINITION");
        if (defaultDefinition != null) {
            definition.append(" constraint ").append(quote(str(column, "DEFAULT_NAME"))).append(" default ").append(defaultDefinition);
        }
        return definition.toString();
    }

    static String dataType(Map<String, Object> column) {
        String type = str(column, "TYPE_NAME");
        if (bool(column, "IS_USER_DEFINED")) {
            return quote(str(column, "TYPE_SCHEMA")) + "." + quote(type);
        }

        int maxLength = integer(column, "MAX_LENGTH");
        return switch (type) {
            case "char", "varchar", "binary", "varbinary" -> type + "(" + (maxLength == -1 ? "max" : String.valueOf(maxLength)) + ")";
            case "nchar", "nvarchar" -> type + "(" + (maxLength == -1 ? "max" : String.valueOf(maxLength / 2)) + ")";
            case "decimal", "numeric" -> type + "(" + integer(column, "PRECISION") + ", " + integer(column, "SCALE") + ")";
            case "datetime2", "time", "datetimeoffset" -> type + "(" + integer(column, "SCALE") + ")";
            case "float" -> integer(column, "PRECISION") == 53 ? type : type + "(" + integer(column, "PRECISION") + ")";
            default -> type;
        };
    }

    private static String indexColumns(List<Map<String, Object>> rows) {
        StringJoiner joiner = new StringJoiner(", ");
        for (Map<String, Object> row : rows) {
            joiner.add(quote(str(row, "COLUMN_NAME")) + (bool(row, "IS_DESCENDING") ? " desc" : ""));
        }
        return joiner.toString();
    }

    private static void appendReferentialAction(StringBuilder definition, String event, String action) {
        if (action == null || action.equals("NO_ACTION")) return;
        definition.append(" on ").append(event).append(' ').append(action.toLowerCase().replace('_', ' '));
    }

    private static void appendDisabledConstraint(StringBuilder ddl, String schema, String table, Map<String, Object> constraint) {
        if (!bool(constraint, "IS_DISABLED")) return;
        ddl.append("alter table ").append(quote(schema)).append('.').append(quote(table))
                .append(" nocheck constraint ").append(quote(str(constraint, "CONSTRAINT_NAME"))).append(";\n");
    }

    /** groups consecutive rows by the value of the given column (rows are expected sorted by that column) */
    private static List<List<Map<String, Object>>> group(List<Map<String, Object>> rows, String column) {
        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            groups.computeIfAbsent(str(row, column), k -> new ArrayList<>()).add(row);
        }
        return new ArrayList<>(groups.values());
    }

    static String quote(String identifier) {
        return identifier == null ? null : "[" + identifier.replace("]", "]]") + "]";
    }

    private static String str(Map<String, Object> row, String column) {
        Object value = row.get(column);
        return value == null ? null : value.toString();
    }

    private static int integer(Map<String, Object> row, String column) {
        Object value = row.get(column);
        return value instanceof Number number ? number.intValue() : value == null ? 0 : Integer.parseInt(value.toString());
    }

    private static boolean bool(Map<String, Object> row, String column) {
        Object value = row.get(column);
        if (value instanceof Boolean b) return b;
        if (value instanceof Number number) return number.intValue() != 0;
        return value != null && (value.toString().equals("1") || value.toString().equalsIgnoreCase("true"));
    }
}
