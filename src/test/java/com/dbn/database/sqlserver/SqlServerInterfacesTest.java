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
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.net.URL;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SqlServerInterfacesTest {

    @Test
    public void testMetadataStatementsDeclared() throws Exception {
        Set<String> ids = loadStatementIds("sqlserver_metadata_interface.xml");
        for (String id : List.of(
                "schemas", "users", "tables", "views",
                "dataset-columns", "all-dataset-columns",
                "constraints", "all-constraints",
                "column-constraint-relations", "all-column-constraint-relations",
                "column-relations", "all-column-relations",
                "indexes", "all-indexes", "column-index-relations", "all-column-index-relations",
                "dataset-triggers", "all-dataset-triggers",
                "functions", "procedures", "method-arguments", "all-method-arguments",
                "sequences", "synonyms",
                "view-source-code", "object-source-code", "dataset-trigger-source-code", "object-change-timestamp",
                "load-distinct-values", "validate-connection", "session-user", "count-pending-transactions",
                "sessions", "session-sql", "kill-session",
                "enable-trigger", "disable-trigger", "enable-constraint", "disable-constraint")) {
            Assert.assertTrue("missing metadata statement " + id, ids.contains(id));
        }
    }

    @Test
    public void testDataDefinitionStatementsDeclared() throws Exception {
        Set<String> ids = loadStatementIds("sqlserver_ddl_interface.xml");
        for (String id : List.of(
                "rename-table", "rename-column", "rename-index", "rename-constraint",
                "create-view", "change-view", "create-object", "update-object",
                "drop-object", "drop-object-if-exists", "drop-user", "drop-constraint",
                "ddl-module", "ddl-table-columns", "ddl-table-keys", "ddl-table-foreign-keys", "ddl-table-checks",
                "ddl-table-indexes", "ddl-index", "ddl-sequence", "ddl-synonym")) {
            Assert.assertTrue("missing ddl statement " + id, ids.contains(id));
        }
    }

    @Test
    public void testSessionIdValidation() throws SQLException {
        Assert.assertEquals(53, SqlServerMetadataInterface.parseSessionId(53));
        Assert.assertEquals(53, SqlServerMetadataInterface.parseSessionId(" 53 "));
        Assert.assertThrows(SQLException.class, () -> SqlServerMetadataInterface.parseSessionId("53; drop table x"));
        Assert.assertThrows(SQLException.class, () -> SqlServerMetadataInterface.parseSessionId(0));
        Assert.assertThrows(SQLException.class, () -> SqlServerMetadataInterface.parseSessionId(null));
    }

    private static Set<String> loadStatementIds(String fileName) throws Exception {
        URL resource = SqlServerInterfacesTest.class.getResource(fileName);
        Assert.assertNotNull("resource not found: " + fileName, resource);

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(true);
        Document document;
        try (InputStream inputStream = resource.openStream()) {
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() {
                @Override
                public void error(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException {
                    throw e;
                }
            });
            document = builder.parse(inputStream, resource.toExternalForm());
        }

        Set<String> ids = new HashSet<>();
        NodeList processors = document.getElementsByTagName("statement-execution-processor");
        for (int i = 0; i < processors.getLength(); i++) {
            String id = ((Element) processors.item(i)).getAttribute("id");
            Assert.assertTrue("duplicate statement " + id, ids.add(id));
        }
        return ids;
    }
}
