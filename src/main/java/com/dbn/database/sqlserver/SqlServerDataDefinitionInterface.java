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

import com.dbn.code.common.style.DBLCodeStyleManager;
import com.dbn.code.common.style.options.CodeStyleCaseOption;
import com.dbn.code.common.style.options.CodeStyleCaseSettings;
import com.dbn.code.psql.style.PSQLCodeStyle;
import com.dbn.connection.Resources;
import com.dbn.connection.jdbc.DBNConnection;
import com.dbn.database.DatabaseObjectTypeId;
import com.dbn.database.common.DatabaseDataDefinitionInterfaceImpl;
import com.dbn.database.interfaces.DatabaseInterfaces;
import com.dbn.ddl.options.DDLFileSettings;
import com.dbn.editor.DBContentType;
import com.dbn.language.sql.SQLLanguage;
import com.dbn.object.factory.model.DBObjectSpec;
import com.dbn.object.factory.model.DBObjectSpecList;
import com.dbn.object.type.DBObjectType;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.dbn.common.util.Lists.lastElement;
import static com.dbn.common.util.Strings.cachedLowerCase;
import static com.dbn.common.util.Strings.isEmpty;
import static com.dbn.object.factory.model.DBObjectAttributeType.DATA_TYPE;
import static com.dbn.object.factory.model.DBObjectAttributeType.IS_OUTPUT;
import static com.dbn.object.factory.model.DBObjectAttributeType.RETURN_ARGUMENT;
import static com.dbn.object.type.DBObjectType.ARGUMENT;

@NonNls
public class SqlServerDataDefinitionInterface extends DatabaseDataDefinitionInterfaceImpl {

    public SqlServerDataDefinitionInterface(DatabaseInterfaces provider) {
        super("sqlserver_ddl_interface.xml", provider);
    }

    @Override
    public String createDDLStatement(Project project, DatabaseObjectTypeId objectTypeId, String userName, String schemaName, String objectName, DBContentType contentType, String code, String alternativeDelimiter) {
        schemaName = quoted(schemaName);
        objectName = quoted(objectName);

        if (isEmpty(alternativeDelimiter)) {
            alternativeDelimiter = getInterfaces().getCompatibilityInterface().getDefaultAlternativeStatementDelimiter();
        }

        DDLFileSettings ddlFileSettings = DDLFileSettings.getInstance(project);
        boolean useQualified = ddlFileSettings.getGeneralSettings().isUseQualifiedObjectNames();
        boolean makeRerunnable = ddlFileSettings.getGeneralSettings().isMakeScriptsRerunnable();

        CodeStyleCaseSettings caseSettings = DBLCodeStyleManager.getInstance(project).getCodeStyleCaseSettings(SQLLanguage.INSTANCE);
        CodeStyleCaseOption kco = caseSettings.getKeywordCaseOption();
        String create = kco.format(makeRerunnable ? "create or alter " : "create "); // "create or alter" requires SQL Server 2016 SP1

        if (objectTypeId == DatabaseObjectTypeId.VIEW) {
            return create + kco.format("view ") +
                    (useQualified ? schemaName + "." : "") + objectName +
                    kco.format(" as\n") +
                    code + "\n" + alternativeDelimiter + "\n";
        }

        if (objectTypeId.isOneOf(DatabaseObjectTypeId.PROCEDURE, DatabaseObjectTypeId.FUNCTION, DatabaseObjectTypeId.DATASET_TRIGGER)) {
            DatabaseObjectTypeId typeId = objectTypeId == DatabaseObjectTypeId.DATASET_TRIGGER ? DatabaseObjectTypeId.TRIGGER : objectTypeId;
            String objectType = cachedLowerCase(typeId.toString());
            code = updateNameQualification(code, useQualified, objectType, schemaName, objectName, caseSettings);
            return create + code + "\n" + alternativeDelimiter + "\n";
        }
        return code;
    }

    @Override
    public String extractDDLStatement(String ownerName, String objectName, String objectType, DBNConnection connection) throws SQLException {
        String schema = unquoted(ownerName);
        String name = unquoted(objectName);
        return switch (objectType) {
            case "VIEW", "PROCEDURE", "FUNCTION", "TRIGGER" -> {
                List<Map<String, Object>> rows = loadRows(connection, "ddl-module", schema, name);
                if (rows.isEmpty() || rows.get(0).get("definition") == null) {
                    throw new SQLException("Source of " + objectType.toLowerCase() + " " + ownerName + "." + objectName + " is not available (object not found or encrypted)");
                }
                yield rows.get(0).get("definition").toString().strip() + "\n";
            }
            case "TABLE" -> SqlServerDdlBuilder.createTable(schema, name,
                    loadRows(connection, "ddl-table-columns", schema, name),
                    loadRows(connection, "ddl-table-keys", schema, name),
                    loadRows(connection, "ddl-table-foreign-keys", schema, name),
                    loadRows(connection, "ddl-table-checks", schema, name),
                    loadRows(connection, "ddl-table-indexes", schema, name));
            case "INDEX" -> {
                List<Map<String, Object>> rows = loadRows(connection, "ddl-index", schema, name);
                if (rows.isEmpty()) throw new SQLException("Index " + objectName + " not found");
                yield SqlServerDdlBuilder.createIndex(rows);
            }
            case "SEQUENCE" -> {
                List<Map<String, Object>> rows = loadRows(connection, "ddl-sequence", schema, name);
                if (rows.isEmpty()) throw new SQLException("Sequence " + objectName + " not found");
                yield SqlServerDdlBuilder.createSequence(schema, name, rows.get(0));
            }
            case "SYNONYM" -> {
                List<Map<String, Object>> rows = loadRows(connection, "ddl-synonym", schema, name);
                if (rows.isEmpty()) throw new SQLException("Synonym " + objectName + " not found");
                yield SqlServerDdlBuilder.createSynonym(schema, name, String.valueOf(rows.get(0).get("BASE_OBJECT_NAME")));
            }
            default -> throw new SQLException("DDL extraction is not supported for " + objectType.toLowerCase() + " objects");
        };
    }

    private List<Map<String, Object>> loadRows(DBNConnection connection, String statementId, Object... arguments) throws SQLException {
        ResultSet resultSet = null;
        try {
            resultSet = executeQuery(connection, statementId, arguments);
            ResultSetMetaData metaData = resultSet.getMetaData();
            List<Map<String, Object>> rows = new ArrayList<>();
            while (resultSet.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= metaData.getColumnCount(); i++) {
                    row.put(metaData.getColumnLabel(i), resultSet.getObject(i));
                }
                rows.add(row);
            }
            return rows;
        } finally {
            Resources.close(resultSet);
        }
    }

    /*********************************************************
     *                   CHANGE statements                   *
     *********************************************************/
    @Override
    public void updateTrigger(String ownerName, String tableName, String triggerName, String oldCode, String newCode, DBNConnection connection) throws SQLException {
        executeUpdate(connection, "update-object", newCode);
    }

    @Override
    public void updateObject(String ownerName, String objectName, String objectType, String oldCode, String newCode, DBNConnection connection) throws SQLException {
        // source content starts with "<type> <name>" (e.g. "procedure dbo.x ...") - "alter" keeps permissions and dependencies
        executeUpdate(connection, "update-object", newCode);
    }

    /*********************************************************
     *                   CREATE statements                   *
     *********************************************************/
    @Override
    public void createMethod(@NotNull DBObjectSpec methodSpec, DBNConnection connection) throws SQLException {
        Project project = methodSpec.getSchema().getProject();
        CodeStyleCaseSettings caseSettings = PSQLCodeStyle.caseSettings(project);
        CodeStyleCaseOption kco = caseSettings.getKeywordCaseOption();
        CodeStyleCaseOption dco = caseSettings.getDatatypeCaseOption();
        boolean function = methodSpec.getObjectType() == DBObjectType.FUNCTION;

        StringBuilder buffer = new StringBuilder();
        buffer.append(kco.format(function ? "function " : "procedure "));
        buffer.append(methodSpec.getSchemaName(true));
        buffer.append('.');
        buffer.append(methodSpec.getAdjustedObjectName());
        if (function) buffer.append("(");

        DBObjectSpecList arguments = methodSpec.getChildren(ARGUMENT);
        int maxArgNameLength = 0;
        for (DBObjectSpec argument : arguments) {
            maxArgNameLength = Math.max(maxArgNameLength, parameterName(argument).length());
        }

        for (DBObjectSpec argument : arguments) {
            String argumentName = parameterName(argument);
            buffer.append("\n    ");
            buffer.append(argumentName);
            buffer.append(" ".repeat(maxArgNameLength - argumentName.length() + 1));
            buffer.append(dco.format(DATA_TYPE.value(argument)));
            if (!function && IS_OUTPUT.is(argument)) {
                buffer.append(kco.format(" output"));
            }
            if (argument != lastElement(arguments)) {
                buffer.append(",");
            }
        }

        if (function) {
            DBObjectSpec returnArgument = RETURN_ARGUMENT.value(methodSpec);
            buffer.append(")\n");
            buffer.append(kco.format("returns "));
            buffer.append(dco.format(DATA_TYPE.value(returnArgument)));
            buffer.append("\n");
            buffer.append(kco.format("as\nbegin\n\n    return null;\nend"));
        } else {
            buffer.append("\n");
            buffer.append(kco.format("as\nbegin\n    set nocount on;\n\nend"));
        }

        createObject(buffer.toString(), connection);
    }

    private static String parameterName(DBObjectSpec argument) {
        String name = argument.getAdjustedObjectName();
        return name.startsWith("@") ? name : "@" + name;
    }
}
