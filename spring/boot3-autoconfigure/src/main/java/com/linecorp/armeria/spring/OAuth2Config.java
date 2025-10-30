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
package com.linecorp.armeria.spring;

import com.linecorp.armeria.common.annotation.Nullable;

/**
 * OAuth2 configuration properties for Spring Boot integration.
 *
 * <p>Configuration example in application.yml:
 * <pre>{@code
 * armeria:
 *   oauth2:
 *     introspection-uri: https://auth.example.com/oauth2/introspect
 *     client-id: my-client-id
 *     client-secret: my-client-secret
 *     realm: protected-resource
 *     access-token-type: Bearer
 *     permitted-scopes:
 *       - read
 *       - write
 * }</pre>
 */
public class OAuth2Config {

    /**
     * The URI of the OAuth2 token introspection endpoint.
     * This endpoint will be used to validate access tokens.
     */
    @Nullable
    private String introspectionUri;

    /**
     * The client ID to use when authenticating with the introspection endpoint.
     */
    @Nullable
    private String clientId;

    /**
     * The client secret to use when authenticating with the introspection endpoint.
     */
    @Nullable
    private String clientSecret;

    /**
     * The authentication realm to use in WWW-Authenticate challenges.
     * Defaults to "protected resource" if not specified.
     */
    @Nullable
    private String realm;

    /**
     * The access token type to extract from the Authorization header.
     * Defaults to "Bearer" if not specified.
     */
    @Nullable
    private String accessTokenType;

    /**
     * List of permitted OAuth2 scopes. If specified, tokens must have at least one
     * of these scopes to be authorized.
     */
    @Nullable
    private String[] permittedScopes;

    /**
     * Returns the OAuth2 token introspection endpoint URI.
     */
    @Nullable
    public String getIntrospectionUri() {
        return introspectionUri;
    }

    /**
     * Sets the OAuth2 token introspection endpoint URI.
     */
    public void setIntrospectionUri(@Nullable String introspectionUri) {
        this.introspectionUri = introspectionUri;
    }

    /**
     * Returns the client ID for introspection endpoint authentication.
     */
    @Nullable
    public String getClientId() {
        return clientId;
    }

    /**
     * Sets the client ID for introspection endpoint authentication.
     */
    public void setClientId(@Nullable String clientId) {
        this.clientId = clientId;
    }

    /**
     * Returns the client secret for introspection endpoint authentication.
     */
    @Nullable
    public String getClientSecret() {
        return clientSecret;
    }

    /**
     * Sets the client secret for introspection endpoint authentication.
     */
    public void setClientSecret(@Nullable String clientSecret) {
        this.clientSecret = clientSecret;
    }

    /**
     * Returns the authentication realm.
     */
    @Nullable
    public String getRealm() {
        return realm;
    }

    /**
     * Sets the authentication realm.
     */
    public void setRealm(@Nullable String realm) {
        this.realm = realm;
    }

    /**
     * Returns the access token type.
     */
    @Nullable
    public String getAccessTokenType() {
        return accessTokenType;
    }

    /**
     * Sets the access token type.
     */
    public void setAccessTokenType(@Nullable String accessTokenType) {
        this.accessTokenType = accessTokenType;
    }

    /**
     * Returns the permitted OAuth2 scopes.
     */
    @Nullable
    public String[] getPermittedScopes() {
        return permittedScopes;
    }

    /**
     * Sets the permitted OAuth2 scopes.
     */
    public void setPermittedScopes(@Nullable String[] permittedScopes) {
        this.permittedScopes = permittedScopes;
    }
}
