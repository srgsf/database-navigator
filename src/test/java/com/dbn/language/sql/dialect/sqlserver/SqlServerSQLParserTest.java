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

package com.dbn.language.sql.dialect.sqlserver;

import com.dbn.language.common.DBLanguageDialectIdentifier;
import com.dbn.test.util.MockApplicationRule;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static com.dbn.language.common.DBLanguageDialectIdentifier.SQLSERVER_PSQL;
import static com.dbn.language.common.DBLanguageDialectIdentifier.SQLSERVER_SQL;

public class SqlServerSQLParserTest {
    @ClassRule
    public static final MockApplicationRule APPLICATION = new MockApplicationRule();

    @Test
    public void corpusParsesWithoutErrors() throws Exception {
        assertCorpusParses("tsql_corpus.sql", SQLSERVER_SQL, 70);
    }

    @Test
    public void ddlCorpusParsesWithoutErrors() throws Exception {
        assertCorpusParses("tsql_ddl_corpus.sql", SQLSERVER_SQL, 40);
    }

    @Test
    public void objectSourceCorpusParsesWithPsqlRoot() throws Exception {
        assertCorpusParses("tsql_psql_corpus.sql", SQLSERVER_PSQL, 5);
    }

    private static void assertCorpusParses(String corpus, DBLanguageDialectIdentifier dialect, int minSamples) throws Exception {
        List<String> failures = new ArrayList<>();
        List<String> samples = loadCorpus(corpus);
        for (String sample : samples) {
            TSqlParserTestSupport.ParseResult result = TSqlParserTestSupport.parse(dialect, sample);
            if (!result.clean()) {
                failures.add(sample.replaceAll("\\s+", " ") + " -> " + result.errors());
            }
        }
        Assert.assertTrue(corpus + " has too few samples", samples.size() >= minSamples);
        Assert.assertTrue(corpus + ": " + failures.size() + " samples failed:\n" + String.join("\n", failures), failures.isEmpty());
    }

    @Test
    public void queriesAreRecognized() {
        assertFirstStatement("select top 10 * from dbo.t with (nolock)", "query_expression");
        assertFirstStatement("with c as (select 1 x) select * from c", "query_expression");
        assertFirstStatement("select * from a cross apply dbo.f(a.id) x order by 1 offset 5 rows", "query_expression");
        assertFirstStatement("merge t using s on t.id = s.id when matched then delete;", "merge_statement");
        assertFirstStatement("exec dbo.p @a = 1", "execute_statement");
    }

    @Test
    public void statementsResolveSpecificType() {
        assertSpecificTypes("select * from dbo.t", "query_expression:QUERY");
        assertSpecificTypes("with c as (select 1 x) select * from c", "query_expression:QUERY");
        assertSpecificTypes("select 1\nGO\nselect top 5 * from t order by 1", "query_expression:QUERY", "query_expression:QUERY");
        assertSpecificTypes("insert into t (a) select a from s", "insert_statement");
        assertSpecificTypes("update t set a = 1", "update_statement");
        assertSpecificTypes("exec dbo.p 1", "execute_statement");
        assertSpecificTypes("if 1 = 1 select 1", "if_statement");
        assertSpecificTypes("begin tran", "begin_transaction_statement");
        assertSpecificTypes("create procedure dbo.p as select 1\nGO\nselect 2", "create_statement", "query_expression:QUERY");
        assertSpecificTypes("drop table if exists dbo.t", "drop_statement");
    }

    private static void assertSpecificTypes(String sql, String... expected) {
        TSqlParserTestSupport.ParseResult result = TSqlParserTestSupport.parse(SQLSERVER_SQL, sql);
        Assert.assertTrue(sql + " -> " + result.errors(), result.clean());
        Assert.assertEquals(sql, List.of(expected), TSqlParserTestSupport.specificStatementTypes(result.root()));
    }

    @Test
    public void batchSeparatorSplitsStatements() {
        TSqlParserTestSupport.ParseResult result = TSqlParserTestSupport.parse(SQLSERVER_SQL, "select 1\nGO\nselect 2\ngo 3\n");
        Assert.assertTrue(result.errors().toString(), result.clean());
        Assert.assertEquals(2, result.statements().stream().filter("query_expression"::equals).count());
    }

    @Test
    public void procedureSourceParsesWithPsqlRoot() {
        TSqlParserTestSupport.ParseResult result = TSqlParserTestSupport.parse(SQLSERVER_PSQL,
                "begin\n set nocount on;\n select @name = name from sales.customer where id = @id;\n if @@rowcount = 0 throw 50000, 'missing', 1;\nend");
        Assert.assertTrue(result.errors().toString(), result.clean());
    }

    @Test
    public void lexerRecognizesTsqlTokens() {
        List<String> tokens = TSqlParserTestSupport.tokens(SQLSERVER_SQL,
                "select [my col], \"q\", N'x''y', @v, @@rowcount, #tmp, ##g, 0x1F, $(var) from t -- c\nGO");
        Assert.assertTrue(tokens.toString(), tokens.contains("IDENTIFIER:[my col]"));
        Assert.assertTrue(tokens.toString(), tokens.contains("IDENTIFIER:\"q\""));
        Assert.assertTrue(tokens.toString(), tokens.contains("STRING:N'x''y'"));
        Assert.assertTrue(tokens.toString(), tokens.contains("VARIABLE:@v"));
        Assert.assertTrue(tokens.toString(), tokens.contains("VARIABLE:@@rowcount"));
        Assert.assertTrue(tokens.toString(), tokens.contains("IDENTIFIER:#tmp"));
        Assert.assertTrue(tokens.toString(), tokens.contains("IDENTIFIER:##g"));
        Assert.assertTrue(tokens.toString(), tokens.contains("NUMBER:0x1F"));
        Assert.assertTrue(tokens.toString(), tokens.contains("VARIABLE:$(var)"));
        Assert.assertTrue(tokens.toString(), tokens.contains("KW_GO:GO"));
    }

    private static void assertFirstStatement(String sql, String expected) {
        TSqlParserTestSupport.ParseResult result = TSqlParserTestSupport.parse(SQLSERVER_SQL, sql);
        Assert.assertTrue(sql + " -> " + result.errors(), result.clean());
        Assert.assertTrue(sql + " -> " + result.statements(), result.statements().contains(expected));
    }

    private static List<String> loadCorpus(String name) throws Exception {
        try (InputStream inputStream = SqlServerSQLParserTest.class.getResourceAsStream(name)) {
            Assert.assertNotNull(inputStream);
            String text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            List<String> samples = new ArrayList<>();
            for (String sample : text.split("(?m)^----\\s*$")) {
                if (!sample.isBlank()) samples.add(sample.strip());
            }
            return samples;
        }
    }
}
