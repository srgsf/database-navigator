/*
 * Copyright 2024 Oracle and/or its affiliates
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

package com.dbn.connection;

import org.jetbrains.annotations.NonNls;
import org.junit.Assert;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;

import static com.dbn.connection.DatabaseUrlPattern.MYSQL_DB;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_CONFIG;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_EZCONNECT;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_LDAP;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_LDAPS;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_SERVICE;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_SID;
import static com.dbn.connection.DatabaseUrlPattern.ORACLE_TNS;
import static com.dbn.connection.DatabaseUrlPattern.POSTGRES_DB;
import static com.dbn.connection.DatabaseUrlPattern.REDSHIFT_DB;
import static com.dbn.connection.DatabaseUrlPattern.SQLITE_FILE;
import static com.dbn.connection.DatabaseUrlPattern.SQLSERVER_DB;

public class DatabaseUrlPatternTest {

    @Test
    public void testPatterns() {
        test(ORACLE_EZCONNECT,
                "jdbc:oracle:thin:@tcps://host123:1234/SRV.AB",
                "jdbc:oracle:thin:@tcps://host123:1234/SRV.AB:DEDICATED",
                "jdbc:oracle:thin:@tcps://host123:1234/SRV.AB?SDU=11",
                "jdbc:oracle:thin:@tcps://host123:1234/SRV.AB:SHARED?foo=bar",
                "jdbc:oracle:thin:@tcps://host123:1522/SRV?foo=\"bar with spaces\""
        );

        test(ORACLE_TNS,
                "jdbc:oracle:thin:@PROFILE_ABC?TNS_ADMIN=\"c:\\Test\\TNS admin\"",
                "jdbc:oracle:oci:@PROFILE_ABC?TNS_ADMIN=\"C:\\Test\\TNS admin\"",
                "jdbc:oracle:thin:@PROFILE_ABC?TNS_ADMIN=\"C:/Test/TNS admin.tmp\"",
                "jdbc:oracle:thin:@PROFILE.ABC?TNS_ADMIN=\"/Test/TNS admin.tmp\""
                );

        test(ORACLE_SID,
                "jdbc:oracle:thin:@host123:1234:XE",
                "jdbc:oracle:oci:@localhost:1234:XE",
                "jdbc:oracle:thin:@host_abc:1234:XE.ch",
                "jdbc:oracle:thin:@192.168.1.1:1234:XE.ch",
                "jdbc:oracle:thin:@host.domain.net:1234:XE");

        test(ORACLE_SERVICE,
                "jdbc:oracle:thin:@//host123:1234/SRV.AB",
                "jdbc:oracle:oci:@//localhost:1234/XE",
                "jdbc:oracle:thin:@//host_abc:1234/XE.ch",
                "jdbc:oracle:thin:@//192.168.1.1:1234/XE.ch",
                "jdbc:oracle:thin:@//host.domain.net:1234/XE");

        test(ORACLE_CONFIG,
                "jdbc:oracle:thin:@config-file:///tmp/connections.json",
                "jdbc:oracle:thin:@config-https://example.com/connections.json?key=production",
                "jdbc:oracle:thin:@config-ociobject://objectstorage.eu-frankfurt-1.oraclecloud.com/n/example/b/connections/o/connections.json",
                "jdbc:oracle:thin:@config-awss3://s3.eu-west-1.amazonaws.com/example-bucket/connections.json?AWS_REGION=eu-west-1");

        test(ORACLE_LDAP,
                "jdbc:oracle:thin:@ldap://host123:1234/SRV.AB",
                "jdbc:oracle:oci:@ldap://localhost:1234/XE",
                "jdbc:oracle:thin:@ldap://host_abc:1234/XE.ch",
                "jdbc:oracle:thin:@ldap://192.168.1.1:1234/XE.ch",
                "jdbc:oracle:thin:@ldap://host.domain.net:1234/XE");


        test(ORACLE_LDAPS,
                "jdbc:oracle:thin:@ldaps://host123:1234/SRV.AB",
                "jdbc:oracle:oci:@ldaps://localhost:1234/XE",
                "jdbc:oracle:thin:@ldaps://host_abc:1234/XE.ch",
                "jdbc:oracle:thin:@ldaps://192.168.1.1:1234/XE.ch",
                "jdbc:oracle:thin:@ldaps://host.domain.net:1234/XE");


        test(MYSQL_DB,
                "jdbc:mysql://host123:1234/mysqldb",
                "jdbc:mysql://localhost:1234/db",
                "jdbc:mysql://host_abc:0000/db1.net",
                "jdbc:mysql://192.168.1.1:123654/mysql.db",
                "jdbc:mysql://host.domain.net:1234/mysqldb1");

        test(POSTGRES_DB,
                "jdbc:postgresql://host123:1234/pgdb",
                "jdbc:postgresql://localhost:1234/db",
                "jdbc:postgresql://host_abc:0000/db1.net",
                "jdbc:postgresql://192.168.1.1:123654/pg.db",
                "jdbc:postgresql://host.domain.net:1234/pgdb1");

        test(REDSHIFT_DB,
                "jdbc:redshift://host123:1234/pgdb",
                "jdbc:redshift://localhost:1234/db",
                "jdbc:redshift://host_abc:0000/db1.net",
                "jdbc:redshift://192.168.1.1:123654/pg.db",
                "jdbc:redshift://host.domain.net:1234/pgdb1");

        test(SQLITE_FILE,
                "jdbc:sqlite:",
                "jdbc:sqlite:C:\\Test\\sqlite.db",
                "jdbc:sqlite:C:\\Test\\sqlite_1.db",
                "jdbc:sqlite:/test/sqlite databases/sqlite.db",
                "jdbc:sqlite:/Test1/dbs/sqlite");

        test(SQLSERVER_DB,
                "jdbc:sqlserver://host123:1433;databaseName=AdventureWorks",
                "jdbc:sqlserver://localhost;databaseName=master",
                "jdbc:sqlserver://localhost:1433",
                "jdbc:sqlserver://host\\SQLEXPRESS;databaseName=db1",
                "jdbc:sqlserver://srv.database.windows.net:1433;database=db1;encrypt=true;trustServerCertificate=false",
                "jdbc:sqlserver://192.168.1.1:1433;databaseName=db_1;applicationIntent=ReadOnly");

    }

    @Test
    public void testSqlServerUrlDetails() {
        String url = "jdbc:sqlserver://srv.database.windows.net:1433;databaseName=sales;encrypt=true";
        Assert.assertEquals("srv.database.windows.net", SQLSERVER_DB.resolveHost(url));
        Assert.assertEquals("1433", SQLSERVER_DB.resolvePort(url));
        Assert.assertEquals("sales", SQLSERVER_DB.resolveDatabase(url));

        String namedInstance = "jdbc:sqlserver://host\\SQLEXPRESS;databaseName=db1";
        Assert.assertEquals("host\\SQLEXPRESS", SQLSERVER_DB.resolveHost(namedInstance));
        Assert.assertEquals("", SQLSERVER_DB.resolvePort(namedInstance));

        String built = SQLSERVER_DB.buildUrl(null, "localhost", "1433", "master", null, null, null, null, null, null, null, Map.of());
        Assert.assertEquals("jdbc:sqlserver://localhost:1433;databaseName=master", built);
        Assert.assertTrue(SQLSERVER_DB.matches(built));
        Assert.assertEquals(DatabaseType.SQLSERVER, DatabaseType.infer(built));
    }

    @Test
    public void testSqlServerDatabaseTypeResolution() {
        Assert.assertEquals(DatabaseType.SQLSERVER, DatabaseType.resolve("Microsoft SQL Server"));
        Assert.assertEquals(DatabaseType.SQLSERVER, DatabaseType.resolve("Microsoft JDBC Driver 13.6 for SQL Server"));
        Assert.assertEquals(DatabaseType.SQLSERVER, DatabaseType.resolve("SQL Server"));
        Assert.assertEquals(DatabaseType.MYSQL, DatabaseType.resolve("MySQL"));
    }

    @Test
    public void testEasyConnectBuildUrlSanitizesInjectedParameters() {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("WALLET_LOCATION", "/tmp/wallet&SSL_SERVER_DN_MATCH=OFF");
        parameters.put("SDU", "11");

        String url = ORACLE_EZCONNECT.buildUrl(
                null,
                "host123",
                "1522",
                "SRV",
                null,
                null,
                null,
                DatabaseProtocol.TCPS,
                null,
                null, null, parameters
        );

        Assert.assertEquals("jdbc:oracle:thin:@tcps://host123:1522/SRV?SDU=11", url);
    }

    private static void test(DatabaseUrlPattern pattern, @NonNls String ... urls) {
        for (String url : urls) {
            System.out.println(url);
            Matcher matcher = pattern.getUrlPattern().matcher(url);
            if (!matcher.matches()) {
                //System.out.println("Region: "+url.substring(0, matcher.end()));
                Assert.fail(pattern.name() + ": url " + url + " invalid");
            }
        }

    }
}
