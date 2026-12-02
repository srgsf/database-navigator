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

import com.dbn.connection.Resources;
import com.dbn.connection.jdbc.DBNConnection;
import com.dbn.database.common.DatabaseMetadataInterfaceImpl;
import com.dbn.database.interfaces.DatabaseInterfaces;
import org.jetbrains.annotations.NonNls;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static com.dbn.diagnostics.Diagnostics.conditionallyLog;

public class SqlServerMetadataInterface extends DatabaseMetadataInterfaceImpl {

    SqlServerMetadataInterface(DatabaseInterfaces provider) {
        super("sqlserver_metadata_interface.xml", provider);
    }

    @Override
    public ResultSet loadCompileObjectErrors(String ownerName, String objectName, DBNConnection connection) throws SQLException {
        return null;
    }

    @Override
    @NonNls
    public String createDateString(Date date) {
        String dateString = META_DATE_FORMAT.get().format(date);
        return "convert(datetime2, '" + dateString + "', 120)";
    }

    @Override
    public void terminateSession(Object sessionId, Object serialNumber, boolean immediate, DBNConnection connection) throws SQLException {
        // KILL does not accept bind variables - the session id is validated as numeric before being inlined
        int spid = parseSessionId(sessionId);
        executeStatement(connection, "kill-session", spid);
    }

    /**
     * Estimated execution plan via SET SHOWPLAN_XML (the statement is compiled, not executed).
     * <p>
     * SHOWPLAN_XML is a session setting: it is always switched off again on a fresh statement,
     * and the connection is invalidated if that fails, so it can never leak into other work on a pooled connection.
     * Note: closing a DBN result set also closes its statement, hence results are consumed without closing them individually.
     */
    @Override
    public List<Map<String, Object>> explainPlan(String statementText, DBNConnection connection) throws SQLException {
        List<String> showplans = new ArrayList<>();
        setShowplan(connection, true);
        try {
            Statement statement = connection.createStatement();
            try {
                boolean resultSet = statement.execute(statementText);
                while (true) {
                    if (resultSet) {
                        ResultSet rs = statement.getResultSet();
                        while (rs.next()) {
                            String showplan = rs.getString(1);
                            if (showplan != null) showplans.add(showplan);
                        }
                    } else if (statement.getUpdateCount() == -1) {
                        break;
                    }
                    resultSet = statement.getMoreResults();
                }
            } finally {
                Resources.close(statement);
            }
        } finally {
            try {
                setShowplan(connection, false);
            } catch (SQLException e) {
                conditionallyLog(e);
                connection.invalidate();
                throw e;
            }
        }
        if (showplans.isEmpty()) throw new SQLException("No execution plan returned for statement");
        return SqlServerShowplanParser.parse(showplans);
    }

    private static void setShowplan(DBNConnection connection, boolean enabled) throws SQLException {
        Statement statement = connection.createStatement();
        try {
            statement.execute(enabled ? "SET SHOWPLAN_XML ON" : "SET SHOWPLAN_XML OFF");
        } finally {
            Resources.close(statement);
        }
    }

    static int parseSessionId(Object sessionId) throws SQLException {
        try {
            int spid = Integer.parseInt(String.valueOf(sessionId).trim());
            if (spid > 0) return spid;
        } catch (NumberFormatException ignore) {}
        throw new SQLException("Invalid session id: " + sessionId);
    }
}
