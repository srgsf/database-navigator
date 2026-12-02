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

import com.dbn.data.type.GenericDataType;
import com.dbn.database.common.DatabaseNativeDataTypes;

import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;

public class SqlServerNativeDataTypes extends DatabaseNativeDataTypes {
    {
        createNumericDefinition("TINYINT", Short.class, Types.TINYINT);
        createNumericDefinition("SMALLINT", Short.class, Types.SMALLINT);
        createNumericDefinition("INT", Integer.class, Types.INTEGER);
        createNumericDefinition("BIGINT", Long.class, Types.BIGINT);
        createNumericDefinition("DECIMAL", BigDecimal.class, Types.DECIMAL);
        createNumericDefinition("NUMERIC", BigDecimal.class, Types.NUMERIC);
        createNumericDefinition("MONEY", BigDecimal.class, Types.DECIMAL);
        createNumericDefinition("SMALLMONEY", BigDecimal.class, Types.DECIMAL);
        createNumericDefinition("FLOAT", Double.class, Types.DOUBLE);
        createNumericDefinition("REAL", Float.class, Types.REAL);

        createLiteralDefinition("CHAR", String.class, Types.CHAR);
        createLiteralDefinition("VARCHAR", String.class, Types.VARCHAR);
        createLiteralDefinition("NCHAR", String.class, Types.NCHAR);
        createLiteralDefinition("NVARCHAR", String.class, Types.NVARCHAR);
        createLiteralDefinition("SYSNAME", String.class, Types.NVARCHAR);
        createLiteralDefinition("UNIQUEIDENTIFIER", String.class, Types.CHAR);
        createLiteralDefinition("SQL_VARIANT", String.class, Types.VARCHAR);
        createLiteralDefinition("HIERARCHYID", String.class, Types.VARBINARY);

        createLargeValueDefinition("TEXT", Clob.class, Types.CLOB, GenericDataType.CLOB);
        createLargeValueDefinition("NTEXT", Clob.class, Types.NCLOB, GenericDataType.NCLOB);
        createLargeValueDefinition("IMAGE", Blob.class, Types.BLOB, GenericDataType.BLOB);

        createLiteralDefinition("BINARY", String.class, Types.BINARY);
        createLiteralDefinition("VARBINARY", String.class, Types.VARBINARY);
        createLiteralDefinition("TIMESTAMP", String.class, Types.BINARY); // rowversion (not a date/time type)
        createLiteralDefinition("ROWVERSION", String.class, Types.BINARY);

        createDateTimeDefinition("DATE", Date.class, Types.DATE);
        createDateTimeDefinition("TIME", Time.class, Types.TIME);
        createDateTimeDefinition("DATETIME", Timestamp.class, Types.TIMESTAMP);
        createDateTimeDefinition("DATETIME2", Timestamp.class, Types.TIMESTAMP);
        createDateTimeDefinition("SMALLDATETIME", Timestamp.class, Types.TIMESTAMP);
        createDateTimeDefinition("DATETIMEOFFSET", Timestamp.class, Types.TIMESTAMP_WITH_TIMEZONE);

        createBasicDefinition("BIT", Boolean.class, Types.BIT, GenericDataType.BOOLEAN);
        createLiteralDefinition("XML", String.class, Types.LONGNVARCHAR);
        createBasicDefinition("JSON", String.class, Types.VARCHAR, GenericDataType.JSON); // SQL Server 2025 / Azure SQL
        createBasicDefinition("GEOMETRY", Object.class, Types.VARBINARY, GenericDataType.OBJECT);
        createBasicDefinition("GEOGRAPHY", Object.class, Types.VARBINARY, GenericDataType.OBJECT);
    }
}
