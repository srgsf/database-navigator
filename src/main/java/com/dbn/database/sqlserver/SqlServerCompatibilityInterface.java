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

import com.dbn.common.database.AuthenticationInfo;
import com.dbn.common.util.Chars;
import com.dbn.common.util.Strings;
import com.dbn.connection.AuthenticationTokenType;
import com.dbn.connection.AuthenticationType;
import com.dbn.connection.ConnectorProperties;
import com.dbn.connection.config.ConnectionSettings;
import com.dbn.connection.config.ConnectionSslSettings;
import com.dbn.data.sorting.SortDirection;
import com.dbn.database.DatabaseFeature;
import com.dbn.database.DatabaseObjectTypeId;
import com.dbn.database.common.DatabaseCompatibilityInterfaceImpl;
import com.dbn.editor.session.SessionStatus;
import com.dbn.language.common.quotes.QuoteDefinition;
import com.dbn.language.common.quotes.QuotePair;
import com.dbn.object.event.ObjectChangeAction;
import com.intellij.openapi.util.SystemInfo;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static com.dbn.common.util.Commons.nvl;
import static com.dbn.database.DatabaseFeature.CONNECTION_ERROR_RECOVERY;
import static com.dbn.database.DatabaseFeature.CONSTRAINT_MANIPULATION;
import static com.dbn.database.DatabaseFeature.EXPLAIN_PLAN;
import static com.dbn.database.DatabaseFeature.OBJECT_DDL_EXTRACTION;
import static com.dbn.database.DatabaseFeature.OBJECT_CHANGE_MONITORING;
import static com.dbn.database.DatabaseFeature.OBJECT_DISABLING;
import static com.dbn.database.DatabaseFeature.OBJECT_SOURCE_EDITING;
import static com.dbn.database.DatabaseFeature.READONLY_CONNECTIVITY;
import static com.dbn.database.DatabaseFeature.SESSION_BROWSING;
import static com.dbn.database.DatabaseFeature.SESSION_CURRENT_SQL;
import static com.dbn.database.DatabaseFeature.SESSION_KILL;
import static com.dbn.database.DatabaseFeature.TRANSACTIONAL_DDL;
import static com.dbn.database.DatabaseFeature.UPDATABLE_RESULT_SETS;

@NonNls
public class SqlServerCompatibilityInterface extends DatabaseCompatibilityInterfaceImpl {
    /** SQL Server 2012 - first version supporting sequences */
    static final double VERSION_2012 = 11;

    public static final QuoteDefinition IDENTIFIER_QUOTE_DEFINITION = new QuoteDefinition(
            new QuotePair('[', ']'),
            new QuotePair('"', '"'));

    @Override
    public List<DatabaseObjectTypeId> getSupportedObjectTypes() {
        return Arrays.asList(
                DatabaseObjectTypeId.CONSOLE,
                DatabaseObjectTypeId.USER,
                DatabaseObjectTypeId.SCHEMA,
                DatabaseObjectTypeId.TABLE,
                DatabaseObjectTypeId.VIEW,
                DatabaseObjectTypeId.COLUMN,
                DatabaseObjectTypeId.CONSTRAINT,
                DatabaseObjectTypeId.INDEX,
                DatabaseObjectTypeId.DATASET_TRIGGER,
                DatabaseObjectTypeId.FUNCTION,
                DatabaseObjectTypeId.PROCEDURE,
                DatabaseObjectTypeId.ARGUMENT,
                DatabaseObjectTypeId.SEQUENCE,
                DatabaseObjectTypeId.SYNONYM);
    }

    @Override
    public boolean supportsObjectType(DatabaseObjectTypeId objectTypeId, double databaseVersion) {
        if (objectTypeId == DatabaseObjectTypeId.SEQUENCE) return databaseVersion >= VERSION_2012;
        return supportsObjectType(objectTypeId);
    }

    @Override
    public boolean supportsFeature(DatabaseFeature feature, DatabaseObjectTypeId objectTypeId) {
        if (feature == DatabaseFeature.OBJECT_DDL_EXTRACTION) {
            return objectTypeId.isOneOf(
                    DatabaseObjectTypeId.TABLE,
                    DatabaseObjectTypeId.VIEW,
                    DatabaseObjectTypeId.PROCEDURE,
                    DatabaseObjectTypeId.FUNCTION,
                    DatabaseObjectTypeId.DATASET_TRIGGER,
                    DatabaseObjectTypeId.TRIGGER,
                    DatabaseObjectTypeId.INDEX,
                    DatabaseObjectTypeId.SEQUENCE,
                    DatabaseObjectTypeId.SYNONYM);
        }
        return super.supportsFeature(feature, objectTypeId);
    }

    @Override
    public boolean supportsObjectAction(DatabaseObjectTypeId objectTypeId, ObjectChangeAction action) {
        if (action == ObjectChangeAction.RENAME) {
            return objectTypeId.isOneOf(
                    DatabaseObjectTypeId.TABLE,
                    DatabaseObjectTypeId.COLUMN,
                    DatabaseObjectTypeId.INDEX,
                    DatabaseObjectTypeId.CONSTRAINT);
        }
        return super.supportsObjectAction(objectTypeId, action);
    }

    @Override
    public List<DatabaseFeature> getSupportedFeatures() {
        return Arrays.asList(
                EXPLAIN_PLAN,
                OBJECT_DDL_EXTRACTION,
                SESSION_BROWSING,
                SESSION_KILL,
                SESSION_CURRENT_SQL,
                UPDATABLE_RESULT_SETS,
                OBJECT_SOURCE_EDITING,
                OBJECT_CHANGE_MONITORING,
                OBJECT_DISABLING,
                TRANSACTIONAL_DDL,
                CONSTRAINT_MANIPULATION,
                CONNECTION_ERROR_RECOVERY,
                READONLY_CONNECTIVITY);
    }

    @Override
    public SessionStatus getSessionStatus(String statusName) {
        if (Strings.isEmpty(statusName)) return SessionStatus.INACTIVE;
        if (Strings.isOneOfIgnoreCase(statusName, "running", "runnable", "suspended")) return SessionStatus.ACTIVE;
        if (Strings.isOneOfIgnoreCase(statusName, "sleeping", "dormant", "preconnect")) return SessionStatus.INACTIVE;
        return SessionStatus.SNIPED;
    }

    @Override
    public QuoteDefinition getIdentifierQuotes() {
        return IDENTIFIER_QUOTE_DEFINITION;
    }

    @Override
    public String getDefaultAlternativeStatementDelimiter() {
        return "GO";
    }

    /**
     * SQL Server does not support "NULLS FIRST / NULLS LAST" (nulls are always sorted as the lowest values)
     */
    @Override
    public String getOrderByClause(String columnName, SortDirection sortDirection, boolean nullsFirst) {
        return "case when " + columnName + " is null then " + (nullsFirst ? "0" : "1") + " else " + (nullsFirst ? "1" : "0") + " end, " +
                columnName + " " + sortDirection.getSqlToken();
    }

    /**
     * SQL Server has no SELECT ... FOR UPDATE (locking is expressed with table hints)
     */
    @Override
    public String getForUpdateClause() {
        return "";
    }

    @Override
    public String getExplainPlanStatementPrefix() {
        return null; // explain plans are produced with SET SHOWPLAN_XML (see SqlServerMetadataInterface)
    }

    @Override
    public boolean isStatementWarningOutput() {
        return true;
    }

    @Override
    public boolean supportsMultipleResults() {
        return true;
    }

    @Override
    public List<AuthenticationTokenType> getSupportedTokenTypes() {
        return List.of(
                AuthenticationTokenType.AZURE_INTERACTIVE,
                AuthenticationTokenType.AZURE_DEFAULT,
                AuthenticationTokenType.AZURE_SERVICE_PRINCIPAL_TOKEN,
                AuthenticationTokenType.AZURE_SERVICE_PRINCIPAL_CERTIFICATE);
    }

    /**
     * mssql-jdbc derives the Entra ID authority (tenant) and resource from the server
     */
    @Override
    public boolean isAzureTenantAndApplicationIdRequired() {
        return false;
    }

    @Override
    public void initConnectorAuthentication(ConnectorProperties properties, @Nullable AuthenticationInfo authenticationInfo) {
        super.initConnectorAuthentication(properties, authenticationInfo);
        if (authenticationInfo == null) return;

        AuthenticationType authenticationType = authenticationInfo.getType();
        if (authenticationType == AuthenticationType.OS_CREDENTIALS) {
            properties.add(Property.INTEGRATED_SECURITY, "true");
            if (!SystemInfo.isWindows) {
                // the native (sqljdbc_auth) integrated authentication is Windows only - use Kerberos elsewhere
                properties.addMissing(Map.of(Property.AUTHENTICATION_SCHEME, "JavaKerberos"));
            }
        } else if (authenticationType == AuthenticationType.TOKEN) {
            initTokenAuthentication(properties, authenticationInfo);
        }
    }

    /**
     * Microsoft Entra ID authentication modes of mssql-jdbc (requires azure-identity / msal4j on the driver class path)
     */
    private static void initTokenAuthentication(ConnectorProperties properties, AuthenticationInfo authenticationInfo) {
        AuthenticationTokenType tokenType = authenticationInfo.getTokenType();
        if (tokenType == null) return;

        switch (tokenType) {
            case AZURE_INTERACTIVE -> {
                properties.add(Property.AUTHENTICATION, "ActiveDirectoryInteractive");
                String user = authenticationInfo.getUser();
                if (Strings.isNotEmpty(user)) properties.add(Property.USER, user); // login hint
            }
            case AZURE_DEFAULT -> properties.add(Property.AUTHENTICATION, "ActiveDirectoryDefault");
            case AZURE_SERVICE_PRINCIPAL_TOKEN -> {
                properties.add(Property.AUTHENTICATION, "ActiveDirectoryServicePrincipal");
                properties.add(Property.USER, nvl(authenticationInfo.getAzureClientId(), ""));
                properties.add(Property.PASSWORD, Chars.toStringAcceptEmpty(authenticationInfo.getAzureClientSecret()));
            }
            case AZURE_SERVICE_PRINCIPAL_CERTIFICATE -> {
                properties.add(Property.AUTHENTICATION, "ActiveDirectoryServicePrincipalCertificate");
                properties.add(Property.USER, nvl(authenticationInfo.getAzureClientId(), ""));
                properties.add(Property.CLIENT_CERTIFICATE, nvl(authenticationInfo.getAzureClientCertificateFile(), ""));
                char[] certificatePassword = authenticationInfo.getAzureClientCertificatePassword();
                if (Chars.isNotEmpty(certificatePassword)) {
                    properties.add(Property.CLIENT_KEY_PASSWORD, Chars.toString(certificatePassword));
                }
            }
            default -> {}
        }
    }

    /**
     * Driver defaults apply unless SSL is activated in the connection settings.
     * Explicit driver properties (connection "Properties" tab) always take precedence,
     * e.g. trustServerCertificate=true for servers with self-signed certificates, or encrypt=strict.
     */
    @Override
    public void initConnectorSslConnection(ConnectorProperties properties, ConnectionSettings settings) {
        ConnectionSslSettings sslSettings = settings.getSslSettings();
        if (!sslSettings.isActive()) return;

        super.initConnectorSslConnection(properties, settings);
        properties.addMissing(Map.of(
                Property.ENCRYPT, "true",
                Property.TRUST_SERVER_CERTIFICATE, "false"));
    }

    interface Property {
        String USER = "user";
        String PASSWORD = "password";
        String AUTHENTICATION = "authentication";
        String AUTHENTICATION_SCHEME = "authenticationScheme";
        String INTEGRATED_SECURITY = "integratedSecurity";
        String CLIENT_CERTIFICATE = "clientCertificate";
        String CLIENT_KEY_PASSWORD = "clientKeyPassword";
        String ENCRYPT = "encrypt";
        String TRUST_SERVER_CERTIFICATE = "trustServerCertificate";
    }
}
