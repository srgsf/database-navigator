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
import com.dbn.connection.AuthenticationTokenType;
import com.dbn.connection.AuthenticationType;
import com.dbn.connection.ConnectorProperties;
import com.dbn.test.util.MockApplicationRule;
import com.intellij.openapi.util.SystemInfo;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import java.util.Properties;

/**
 * Maps DBN authentication settings onto the mssql-jdbc connection properties
 * (see https://learn.microsoft.com/en-us/sql/connect/jdbc/connecting-using-azure-active-directory-authentication)
 */
public class SqlServerAuthenticationTest {
    @ClassRule
    public static final MockApplicationRule APPLICATION = new MockApplicationRule();

    private final SqlServerCompatibilityInterface compatibility = new SqlServerCompatibilityInterface();

    @Test
    public void supportsEntraIdTokenTypes() {
        Assert.assertTrue(compatibility.getSupportedTokenTypes().contains(AuthenticationTokenType.AZURE_INTERACTIVE));
        Assert.assertTrue(compatibility.getSupportedTokenTypes().contains(AuthenticationTokenType.AZURE_DEFAULT));
        Assert.assertFalse(compatibility.getSupportedTokenTypes().contains(AuthenticationTokenType.OCI_API_KEY));
        Assert.assertFalse(compatibility.isAzureTenantAndApplicationIdRequired());
    }

    @Test
    public void interactive() {
        AuthenticationInfo info = token(AuthenticationTokenType.AZURE_INTERACTIVE);
        info.setUser("user@contoso.com");
        Properties properties = connect(info);
        Assert.assertEquals("ActiveDirectoryInteractive", properties.getProperty("authentication"));
        Assert.assertEquals("user@contoso.com", properties.getProperty("user"));
        Assert.assertNull(properties.getProperty("password"));
    }

    @Test
    public void defaultCredential() {
        Properties properties = connect(token(AuthenticationTokenType.AZURE_DEFAULT));
        Assert.assertEquals("ActiveDirectoryDefault", properties.getProperty("authentication"));
        Assert.assertNull(properties.getProperty("user"));
    }

    @Test
    public void servicePrincipalSecret() {
        AuthenticationInfo info = token(AuthenticationTokenType.AZURE_SERVICE_PRINCIPAL_TOKEN);
        info.setAzureClientId("app-id");
        info.setAzureClientSecret("s3cret".toCharArray());
        Properties properties = connect(info);
        Assert.assertEquals("ActiveDirectoryServicePrincipal", properties.getProperty("authentication"));
        Assert.assertEquals("app-id", properties.getProperty("user"));
        Assert.assertEquals("s3cret", properties.getProperty("password"));
    }

    @Test
    public void servicePrincipalCertificate() {
        AuthenticationInfo info = token(AuthenticationTokenType.AZURE_SERVICE_PRINCIPAL_CERTIFICATE);
        info.setAzureClientId("app-id");
        info.setAzureClientCertificateFile("/certs/app.pfx");
        info.setAzureClientCertificatePassword("pfx-pass".toCharArray());
        Properties properties = connect(info);
        Assert.assertEquals("ActiveDirectoryServicePrincipalCertificate", properties.getProperty("authentication"));
        Assert.assertEquals("app-id", properties.getProperty("user"));
        Assert.assertEquals("/certs/app.pfx", properties.getProperty("clientCertificate"));
        Assert.assertEquals("pfx-pass", properties.getProperty("clientKeyPassword"));
    }

    @Test
    public void integratedSecurity() {
        AuthenticationInfo info = new AuthenticationInfo(null, true);
        info.setType(AuthenticationType.OS_CREDENTIALS);
        Properties properties = connect(info);
        Assert.assertEquals("true", properties.getProperty("integratedSecurity"));
        Assert.assertEquals(SystemInfo.isWindows ? null : "JavaKerberos", properties.getProperty("authenticationScheme"));
    }

    @Test
    public void explicitAuthenticationSchemeIsKept() {
        AuthenticationInfo info = new AuthenticationInfo(null, true);
        info.setType(AuthenticationType.OS_CREDENTIALS);
        ConnectorProperties properties = new ConnectorProperties();
        properties.add("authenticationScheme", "NTLM");
        compatibility.initConnectorAuthentication(properties, info);
        Assert.assertEquals("NTLM", properties.export().getProperty("authenticationScheme"));
    }

    @Test
    public void userPassword() {
        AuthenticationInfo info = new AuthenticationInfo(null, true);
        info.setType(AuthenticationType.USER_PASSWORD);
        info.setUser("sa");
        info.setPassword("pwd".toCharArray());
        Properties properties = connect(info);
        Assert.assertEquals("sa", properties.getProperty("user"));
        Assert.assertEquals("pwd", properties.getProperty("password"));
        Assert.assertNull(properties.getProperty("authentication"));
    }

    private static AuthenticationInfo token(AuthenticationTokenType tokenType) {
        AuthenticationInfo info = new AuthenticationInfo(null, true);
        info.setType(AuthenticationType.TOKEN);
        info.setTokenType(tokenType);
        return info;
    }

    private Properties connect(AuthenticationInfo info) {
        ConnectorProperties properties = new ConnectorProperties();
        compatibility.initConnectorAuthentication(properties, info);
        return properties.export();
    }
}
