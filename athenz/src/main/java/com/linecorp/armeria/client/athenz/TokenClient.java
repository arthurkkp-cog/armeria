/*
 * Copyright 2025 LINE Corporation
 *
 * LINE Corporation licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */

package com.linecorp.armeria.client.athenz;

import java.util.concurrent.CompletableFuture;

import com.linecorp.armeria.common.annotation.UnstableApi;

/**
 * A client interface for obtaining Athenz tokens.
 * This interface provides a method to asynchronously retrieve tokens for authentication.
 *
 * @see RoleTokenClient
 * @see AccessTokenClient
 * @see AthenzClient#newRoleTokenClient(ZtsBaseClient, String, java.util.List, java.time.Duration)
 * @see AthenzClient#newAccessTokenClient(ZtsBaseClient, String, java.util.List, java.time.Duration)
 */
@UnstableApi
@FunctionalInterface
public interface TokenClient {

    /**
     * Returns a {@link CompletableFuture} that will be completed with the Athenz token.
     * The token is cached and automatically refreshed before it expires.
     */
    CompletableFuture<String> getToken();
}
