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

import com.dbn.database.DatabaseObjectIdentifier;
import com.dbn.database.interfaces.DatabaseMessageParserInterface;
import org.jetbrains.annotations.Nullable;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;

/**
 * Maps SQL Server error numbers (see sys.messages) to DBN exception categories.
 */
public class SqlServerMessageParserInterface implements DatabaseMessageParserInterface {
    static final int INVALID_OBJECT_NAME = 208;
    static final int INVALID_COLUMN_NAME = 207;
    static final int UNKNOWN_DATABASE = 911;
    static final int SCHEMA_NOT_FOUND = 2760;
    static final int LOCK_REQUEST_TIMEOUT = 1222;
    static final int LOGIN_FAILED = 18456;
    static final int PASSWORD_EXPIRED = 18487;
    static final int PASSWORD_MUST_CHANGE = 18488;
    static final int SAVEPOINT_NOT_FOUND = 6401; // cannot roll back - no transaction or savepoint of that name

    @Override
    @Nullable
    public DatabaseObjectIdentifier identifyObject(SQLException exception) {
        return null;
    }

    @Override
    public boolean isTimeoutException(SQLException e) {
        return e instanceof SQLTimeoutException || e.getErrorCode() == LOCK_REQUEST_TIMEOUT;
    }

    @Override
    public boolean isModelException(SQLException e) {
        int code = e.getErrorCode();
        return code == INVALID_OBJECT_NAME || code == INVALID_COLUMN_NAME || code == UNKNOWN_DATABASE || code == SCHEMA_NOT_FOUND;
    }

    @Override
    public boolean isAuthenticationException(SQLException e) {
        return e.getErrorCode() == LOGIN_FAILED;
    }

    @Override
    public boolean isPasswordExpiredException(SQLException e) {
        int code = e.getErrorCode();
        return code == PASSWORD_EXPIRED || code == PASSWORD_MUST_CHANGE;
    }

    @Override
    public boolean isSuccessException(SQLException exception) {
        return false;
    }

    @Override
    public boolean isMissingSavepointException(SQLException exception) {
        return exception.getErrorCode() == SAVEPOINT_NOT_FOUND;
    }
}
