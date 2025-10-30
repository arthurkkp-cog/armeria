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
package com.linecorp.armeria.internal.spring;

import static java.util.Objects.requireNonNull;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import com.linecorp.armeria.common.DependencyInjector;
import com.linecorp.armeria.common.annotation.Nullable;
import com.linecorp.armeria.server.ServerBuilder;
import com.linecorp.armeria.spring.OAuth2Config;

final class OAuth2Support {

    @Nullable
    static DependencyInjector injectOAuth2Decorator(ServerBuilder sb, OAuth2Config oauth2Config,
                                                     @Nullable DependencyInjector dependencyInjector) {
        requireNonNull(sb, "sb");
        requireNonNull(oauth2Config, "oauth2Config");

        try {
            final String introspectionUri = oauth2Config.getIntrospectionUri();
            if (introspectionUri == null) {
                throw new IllegalStateException(
                        "'armeria.oauth2.introspection-uri' is required for OAuth2 configuration");
            }

            final String clientId = oauth2Config.getClientId();
            final String clientSecret = oauth2Config.getClientSecret();
            if (clientId == null || clientSecret == null) {
                throw new IllegalStateException(
                        "'armeria.oauth2.client-id' and 'armeria.oauth2.client-secret' are required " +
                        "for OAuth2 configuration");
            }

            final ClassLoader classLoader = OAuth2Support.class.getClassLoader();
            final MethodHandles.Lookup lookup = MethodHandles.lookup();

            final Class<?> webClientClass = Class.forName(
                    "com.linecorp.armeria.client.WebClient", true, classLoader);
            final MethodHandle webClientOf = lookup.findStatic(
                    webClientClass, "of",
                    MethodType.methodType(webClientClass, String.class));
            final Object introspectClient = webClientOf.invoke(introspectionUri);

            final Class<?> clientAuthClass = Class.forName(
                    "com.linecorp.armeria.common.auth.oauth2.ClientAuthentication", true, classLoader);
            final MethodHandle ofClientPassword = lookup.findStatic(
                    clientAuthClass, "ofClientPassword",
                    MethodType.methodType(clientAuthClass, String.class, String.class));
            final Object clientAuth = ofClientPassword.invoke(clientId, clientSecret);

            final Class<?> authorizerClass = Class.forName(
                    "com.linecorp.armeria.server.auth.oauth2.OAuth2TokenIntrospectionAuthorizer",
                    true, classLoader);
            final Class<?> authorizerBuilderClass = Class.forName(
                    "com.linecorp.armeria.server.auth.oauth2.OAuth2TokenIntrospectionAuthorizerBuilder",
                    true, classLoader);

            final MethodHandle builderMethod = lookup.findStatic(
                    authorizerClass, "builder",
                    MethodType.methodType(authorizerBuilderClass, webClientClass, String.class));
            Object builder = builderMethod.invoke(introspectClient, "/");

            final String realm = oauth2Config.getRealm();
            if (realm != null) {
                final MethodHandle realmMethod = lookup.findVirtual(
                        authorizerBuilderClass, "realm",
                        MethodType.methodType(authorizerBuilderClass, String.class));
                builder = realmMethod.invoke(builder, realm);
            }

            final String accessTokenType = oauth2Config.getAccessTokenType();
            if (accessTokenType != null) {
                final MethodHandle accessTokenTypeMethod = lookup.findVirtual(
                        authorizerBuilderClass, "accessTokenType",
                        MethodType.methodType(authorizerBuilderClass, String.class));
                builder = accessTokenTypeMethod.invoke(builder, accessTokenType);
            }

            final MethodHandle clientAuthMethod = lookup.findVirtual(
                    authorizerBuilderClass, "clientAuthentication",
                    MethodType.methodType(authorizerBuilderClass, clientAuthClass));
            builder = clientAuthMethod.invoke(builder, clientAuth);

            final String[] permittedScopes = oauth2Config.getPermittedScopes();
            if (permittedScopes != null && permittedScopes.length > 0) {
                final MethodHandle permittedScopeMethod = lookup.findVirtual(
                        authorizerBuilderClass, "permittedScope",
                        MethodType.methodType(authorizerBuilderClass, String[].class));
                final java.util.List<Object> args = new java.util.ArrayList<>();
                args.add(builder);
                for (String scope : permittedScopes) {
                    args.add(scope);
                }
                builder = permittedScopeMethod.invokeWithArguments(args);
            }

            final MethodHandle buildMethod = lookup.findVirtual(
                    authorizerBuilderClass, "build",
                    MethodType.methodType(authorizerClass));
            final Object authorizer = buildMethod.invoke(builder);

            final Class<?> authServiceClass = Class.forName(
                    "com.linecorp.armeria.server.auth.AuthService", true, classLoader);
            final Class<?> authServiceBuilderClass = Class.forName(
                    "com.linecorp.armeria.server.auth.AuthServiceBuilder", true, classLoader);
            final Class<?> authorizerInterfaceClass = Class.forName(
                    "com.linecorp.armeria.server.auth.Authorizer", true, classLoader);

            final MethodHandle authServiceBuilderMethod = lookup.findStatic(
                    authServiceClass, "builder",
                    MethodType.methodType(authServiceBuilderClass));
            Object authServiceBuilder = authServiceBuilderMethod.invoke();

            final MethodHandle addOAuth2Method = lookup.findVirtual(
                    authServiceBuilderClass, "addOAuth2",
                    MethodType.methodType(authServiceBuilderClass, authorizerInterfaceClass));
            authServiceBuilder = addOAuth2Method.invoke(authServiceBuilder, authorizer);

            final Class<?> functionClass = Class.forName(
                    "java.util.function.Function", true, classLoader);
            final MethodHandle newDecoratorMethod = lookup.findVirtual(
                    authServiceBuilderClass, "newDecorator",
                    MethodType.methodType(functionClass));
            final Object decorator = newDecoratorMethod.invoke(authServiceBuilder);

            final MethodHandle decoratorMethod = lookup.findVirtual(
                    ServerBuilder.class, "decorator",
                    MethodType.methodType(ServerBuilder.class, functionClass));
            decoratorMethod.invoke(sb, decorator);

            return dependencyInjector;
        } catch (Throwable cause) {
            throw new IllegalStateException("Failed to configure OAuth2 decorator", cause);
        }
    }

    private OAuth2Support() {}
}
