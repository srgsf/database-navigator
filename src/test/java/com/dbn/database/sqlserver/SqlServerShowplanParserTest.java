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

import org.junit.Assert;
import org.junit.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** showplan_join.xml is an estimated plan (SET SHOWPLAN_XML ON) captured from SQL Server */
public class SqlServerShowplanParserTest {

    @Test
    public void convertsOperatorTree() throws Exception {
        List<Map<String, Object>> rows = SqlServerShowplanParser.parse(List.of(load("showplan_join.xml")));

        Map<String, Object> statement = rows.get(0);
        Assert.assertEquals("SELECT", statement.get("OPERATION"));
        Assert.assertNull(statement.get("PARENT_ID"));
        Assert.assertEquals(new BigDecimal("0.00657196"), statement.get("COST"));

        Assert.assertEquals(List.of("SELECT", "Stream Aggregate", "Nested Loops", "Clustered Index Seek", "Index Seek"),
                rows.stream().map(r -> r.get("OPERATION")).toList());

        // parent rows first, every parent known
        Set<Object> seen = new HashSet<>();
        for (Map<String, Object> row : rows) {
            Object parentId = row.get("PARENT_ID");
            Assert.assertTrue(parentId == null || seen.contains(parentId));
            seen.add(row.get("ID"));
        }

        Map<String, Object> aggregate = rows.get(1);
        Assert.assertEquals("Aggregate", aggregate.get("OPTIONS"));
        Assert.assertEquals(statement.get("ID"), aggregate.get("PARENT_ID"));

        Map<String, Object> join = rows.get(2);
        Assert.assertEquals("Inner Join", join.get("OPTIONS"));
        Assert.assertEquals(join.get("ID"), rows.get(3).get("PARENT_ID"));
        Assert.assertEquals(join.get("ID"), rows.get(4).get("PARENT_ID"));

        Map<String, Object> customerSeek = rows.get(3);
        Assert.assertEquals("sales", customerSeek.get("OBJECT_OWNER"));
        Assert.assertEquals("pk_customer", customerSeek.get("OBJECT_NAME"));
        Assert.assertEquals("INDEX", customerSeek.get("OBJECT_TYPE"));
        Assert.assertEquals("[c].id = (5)", customerSeek.get("ACCESS_PREDICATES"));
        Assert.assertEquals("[c].name", customerSeek.get("PROJECTION"));

        Map<String, Object> ordersSeek = rows.get(4);
        Assert.assertEquals("ix_orders_customer", ordersSeek.get("OBJECT_NAME"));
        Assert.assertEquals("[o].customer_id = (5)", ordersSeek.get("ACCESS_PREDICATES"));
        Assert.assertTrue(String.valueOf(ordersSeek.get("FILTER_PREDICATES")).contains(">($10.0000)"));
    }

    @Test
    public void multipleStatementsGetBatchRoot() throws Exception {
        String plan = load("showplan_join.xml");
        List<Map<String, Object>> rows = SqlServerShowplanParser.parse(List.of(plan, plan));
        Assert.assertEquals("BATCH", rows.get(0).get("OPERATION"));
        Assert.assertEquals(2, rows.stream().filter(r -> "SELECT".equals(r.get("OPERATION"))).count());
    }

    @Test
    public void rejectsDoctypeDeclarations() {
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><ShowPlanXML>&e;</ShowPlanXML>";
        Assert.assertThrows(SQLException.class, () -> SqlServerShowplanParser.parse(List.of(xml)));
    }

    private static String load(String name) throws Exception {
        try (InputStream inputStream = SqlServerShowplanParserTest.class.getResourceAsStream(name)) {
            Assert.assertNotNull(inputStream);
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
