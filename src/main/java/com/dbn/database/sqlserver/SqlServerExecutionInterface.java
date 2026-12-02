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

import com.dbn.common.approval.UserApprovalManager;
import com.dbn.common.database.AuthenticationInfo;
import com.dbn.connection.AuthenticationType;
import com.dbn.connection.SchemaId;
import com.dbn.database.DatabaseScriptClientCommand;
import com.dbn.database.common.DatabaseExecutionInterfaceImpl;
import com.dbn.database.common.execution.JavaExecutionProcessor;
import com.dbn.database.common.execution.MethodExecutionProcessor;
import com.dbn.execution.script.ScriptExecutionInput;
import com.dbn.execution.script.ScriptPasswordDelivery;
import com.dbn.object.DBJavaMethod;
import com.dbn.object.DBMethod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

import static com.dbn.common.approval.UserApprovalAction.PASSWORD_ENVIRONMENT_VARIABLE;

public class SqlServerExecutionInterface extends DatabaseExecutionInterfaceImpl {

    @Override
    public MethodExecutionProcessor createExecutionProcessor(DBMethod method) {
        return createSimpleMethodExecutionProcessor(method);
    }

    @Override
    public MethodExecutionProcessor createDebugExecutionProcessor(DBMethod method) {
        return null;
    }

    @Override
    public JavaExecutionProcessor createExecutionProcessor(DBJavaMethod method) {
        return null;
    }

    @Override
    public JavaExecutionProcessor createDebugExecutionProcessor(DBJavaMethod method) {
        return null;
    }

    /**
     * sqlcmd accepts passwords only through the SQLCMDPASSWORD environment variable (no credential file option).
     * The environment delivery is therefore always used for password authentication, and requires the
     * same explicit user approval as the legacy environment-variable delivery of other database clients.
     */
    @Override
    public void verifyScriptExecutionInput(ScriptExecutionInput executionInput) {
        AuthenticationInfo authenticationInfo = executionInput.getConnection().getAuthenticationInfo();
        if (authenticationInfo.getType() != AuthenticationType.USER_PASSWORD) return;
        if (executionInput.getPasswordDelivery() == ScriptPasswordDelivery.NONE) return;

        UserApprovalManager approvalManager = UserApprovalManager.getInstance();
        approvalManager.ensureApproved(PASSWORD_ENVIRONMENT_VARIABLE, executionInput.getCmdLineInterface());
    }

    @Override
    public DatabaseScriptClientCommand createScriptExecutionCommand(
            @NotNull ScriptExecutionInput executionInput,
            @NotNull File scriptFile,
            @NotNull String scriptContent,
            @Nullable SchemaId schemaId) {
        return new SqlServerScriptClientCommand(
                executionInput,
                scriptFile,
                scriptContent,
                schemaId);
    }
}
