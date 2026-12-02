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
import com.dbn.common.database.DatabaseInfo;
import com.dbn.common.util.Strings;
import com.dbn.connection.AuthenticationType;
import com.dbn.connection.ConnectionHandler;
import com.dbn.connection.SchemaId;
import com.dbn.database.DatabaseScriptClientCommand;
import com.dbn.execution.script.CmdLineInterface;
import com.dbn.execution.script.ScriptExecutionInput;
import com.dbn.execution.script.ScriptPasswordDelivery;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

/**
 * Runs scripts through the Microsoft sqlcmd utility.
 * The script is included with ":r" and executed batch by batch (GO separated) with "-b" (abort on error).
 */
@NonNls
public final class SqlServerScriptClientCommand extends DatabaseScriptClientCommand {
    public SqlServerScriptClientCommand(
            @NotNull ScriptExecutionInput executionInput,
            @NotNull File scriptFile,
            @NotNull String content,
            @Nullable SchemaId schemaId) {
        super(executionInput, scriptFile, content, schemaId);
    }

    @Override
    protected void initExecutable(CmdLineInterface cmdLineInterface, DatabaseInfo databaseInfo, AuthenticationInfo authenticationInfo) {
        initCommand(cmdLineInterface.getExecutablePath());
        addParameter("-S", serverName(databaseInfo));
        addParameter("-d", databaseInfo.getDatabase());
        addParameter("-b"); // abort batch on error and set exit code
        addParameter("-e"); // echo input
    }

    private static String serverName(DatabaseInfo databaseInfo) {
        String host = databaseInfo.getHost();
        String port = databaseInfo.getPort();
        return Strings.isEmpty(port) ? host : host + "," + port;
    }

    @Override
    protected void initAuthentication(CmdLineInterface cmdLineInterface, AuthenticationInfo authenticationInfo) {
        AuthenticationType authType = authenticationInfo.getType();
        if (authType == AuthenticationType.OS_CREDENTIALS) {
            addParameter("-E"); // trusted (integrated) connection
            return;
        }

        if (authType.isOneOf(AuthenticationType.USER, AuthenticationType.USER_PASSWORD)) {
            addParameter("-U", authenticationInfo.getUser());
        }

        if (authType == AuthenticationType.USER_PASSWORD) {
            ScriptPasswordDelivery passwordDelivery = getExecutionInput().getPasswordDelivery();
            if (passwordDelivery != ScriptPasswordDelivery.NONE) {
                // sqlcmd has no credential file support; approval is enforced in SqlServerExecutionInterface
                addEnvironmentVariable("SQLCMDPASSWORD", authenticationInfo.getPassword());
            }
        }
    }

    @Override
    protected void initConsoleCommands(File scriptFile, SchemaId schemaId, ConnectionHandler connection) {
        // SQL Server has no session-level current schema (name resolution uses the user's default schema)
        addStatement(":r \"" + scriptFile.getPath() + "\"");
        addStatement("GO");
        addStatement(":quit");
    }
}
