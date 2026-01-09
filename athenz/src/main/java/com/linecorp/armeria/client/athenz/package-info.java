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

/**
 * Provides the client-side classes and interfaces for <a href="https://www.athenz.io/">Athenz</a> integration.
 *
 * <p>The main entry points are:
 * <ul>
 *   <li>{@link com.linecorp.armeria.client.athenz.AthenzClient} - An HTTP client decorator that automatically
 *       adds Athenz tokens to request headers.</li>
 *   <li>{@link com.linecorp.armeria.client.athenz.TokenClient} - A client interface for directly obtaining
 *       Athenz tokens without using the HTTP decorator pattern. Use
 *       {@link com.linecorp.armeria.client.athenz.AthenzClient#newTokenClient(ZtsBaseClient, String,
 *       com.linecorp.armeria.common.athenz.TokenType)} to create an instance.</li>
 *   <li>{@link com.linecorp.armeria.client.athenz.ZtsBaseClient} - A base client for communicating with
 *       the Athenz ZTS server.</li>
 * </ul>
 */
@UnstableApi
@NonNullByDefault
package com.linecorp.armeria.client.athenz;

import com.linecorp.armeria.common.annotation.NonNullByDefault;
import com.linecorp.armeria.common.annotation.UnstableApi;
