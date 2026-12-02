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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Catalog rows in ddl_catalog_rows.json were exported from SQL Server (the "ddl-*" statements).
 * The DDL generated from them was verified to recreate an identical catalog (round trip).
 */
public class SqlServerDdlBuilderTest {
    private static Map<String, List<List<Map<String, Object>>>> rows;

    @BeforeClass
    public static void loadRows() throws Exception {
        try (InputStream inputStream = SqlServerDdlBuilderTest.class.getResourceAsStream("ddl_catalog_rows.json")) {
            rows = new ObjectMapper().readValue(inputStream, new TypeReference<>() {});
        }
    }

    @Test
    public void createTableWithConstraintsAndDefaults() {
        List<List<Map<String, Object>>> customer = rows.get("customer");
        String ddl = SqlServerDdlBuilder.createTable("sales", "customer", customer.get(0), customer.get(1), customer.get(2), customer.get(3), customer.get(4));
        Assert.assertEquals("""
                create table [sales].[customer] (
                    [id] int identity(1, 1) not null,
                    [code] varchar(20) not null,
                    [name] nvarchar(100) not null,
                    [credit] decimal(12, 2) null,
                    [notes] nvarchar(max) null,
                    [created] datetime2(7) not null constraint [DF__customer__create__398D8EEE] default (sysdatetime()),
                    constraint [pk_customer] primary key clustered ([id]),
                    constraint [uq_customer_code] unique nonclustered ([code]),
                    constraint [ck_customer_credit] check ([credit]>=(0))
                );
                """, ddl);
    }

    @Test
    public void createTableWithForeignKeyAndIndexes() {
        List<List<Map<String, Object>>> orders = rows.get("orders");
        String ddl = SqlServerDdlBuilder.createTable("sales", "orders", orders.get(0), orders.get(1), orders.get(2), orders.get(3), orders.get(4));
        Assert.assertEquals("""
                create table [sales].[orders] (
                    [order_id] int not null,
                    [line_no] int not null,
                    [customer_id] int not null,
                    [amount] money null,
                    constraint [pk_orders] primary key clustered ([order_id], [line_no]),
                    constraint [fk_orders_customer] foreign key ([customer_id]) references [sales].[customer] ([id])
                );

                create nonclustered index [ix_orders_customer] on [sales].[orders] ([customer_id]) include ([amount]);
                """, ddl);
    }

    @Test
    public void createSequenceAndSynonym() {
        Assert.assertEquals("""
                create sequence [sales].[order_seq]
                    as bigint
                    start with 1
                    increment by 1
                    minvalue -9223372036854775808
                    maxvalue 9223372036854775807
                    no cycle
                    cache;
                """, SqlServerDdlBuilder.createSequence("sales", "order_seq", rows.get("sequence").get(0).get(0)));
        Assert.assertEquals("create synonym [sales].[cust] for [sales].[customer];\n",
                SqlServerDdlBuilder.createSynonym("sales", "cust", "[sales].[customer]"));
    }

    @Test
    public void dataTypesAndQuoting() {
        Assert.assertEquals("nvarchar(max)", SqlServerDdlBuilder.dataType(Map.of("TYPE_NAME", "nvarchar", "MAX_LENGTH", -1)));
        Assert.assertEquals("varbinary(16)", SqlServerDdlBuilder.dataType(Map.of("TYPE_NAME", "varbinary", "MAX_LENGTH", 16)));
        Assert.assertEquals("float(24)", SqlServerDdlBuilder.dataType(Map.of("TYPE_NAME", "float", "PRECISION", 24)));
        Assert.assertEquals("float", SqlServerDdlBuilder.dataType(Map.of("TYPE_NAME", "float", "PRECISION", 53)));
        Assert.assertEquals("[dbo].[phone]", SqlServerDdlBuilder.dataType(Map.of("TYPE_NAME", "phone", "TYPE_SCHEMA", "dbo", "IS_USER_DEFINED", true)));
        Assert.assertEquals("[a]]b]", SqlServerDdlBuilder.quote("a]b"));
        Assert.assertEquals("[total] as ([credit]*(2)) persisted",
                SqlServerDdlBuilder.columnDefinition(Map.of("COLUMN_NAME", "total", "COMPUTED_DEFINITION", "([credit]*(2))", "IS_PERSISTED", true)));
    }
}
