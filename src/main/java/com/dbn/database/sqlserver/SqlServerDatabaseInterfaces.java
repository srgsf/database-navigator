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

import com.dbn.connection.DatabaseType;
import com.dbn.database.common.DatabaseEnvironmentInterfaceImpl;
import com.dbn.database.common.DatabaseInterfacesBase;
import com.dbn.database.common.DatabaseNativeDataTypes;
import com.dbn.database.interfaces.DatabaseInterface;
import com.dbn.database.interfaces.DatabaseInterfaceType;
import com.dbn.language.common.DBLanguageDialectIdentifier;
import com.dbn.language.psql.PSQLLanguage;
import com.dbn.language.sql.SQLLanguage;
import lombok.Getter;

/**
 * Microsoft SQL Server (and Azure SQL) database interfaces.
 */
public class SqlServerDatabaseInterfaces extends DatabaseInterfacesBase {
    private final @Getter(lazy = true) DatabaseNativeDataTypes nativeDataTypes = new SqlServerNativeDataTypes();

    public SqlServerDatabaseInterfaces() {
        super(
            SQLLanguage.INSTANCE.getLanguageDialect(DBLanguageDialectIdentifier.SQLSERVER_SQL),
            PSQLLanguage.INSTANCE.getLanguageDialect(DBLanguageDialectIdentifier.SQLSERVER_PSQL));
    }

    @Override
    public DatabaseType getDatabaseType() {
        return DatabaseType.SQLSERVER;
    }

    @Override
    protected DatabaseInterface createInterface(DatabaseInterfaceType interfaceType) {
        return switch (interfaceType) {
            case DRIVER -> new SqlServerDriverInterface();
            case MESSAGE_PARSER -> new SqlServerMessageParserInterface();
            case ENVIRONMENT -> new DatabaseEnvironmentInterfaceImpl();
            case COMPATIBILITY -> new SqlServerCompatibilityInterface();
            case METADATA -> new SqlServerMetadataInterface(this);
            case DATA_DEFINITION -> new SqlServerDataDefinitionInterface(this);
            case EXECUTION -> new SqlServerExecutionInterface();
            default -> null;
        };
    }
}
