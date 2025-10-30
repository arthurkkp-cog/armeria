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
package com.linecorp.armeria.spring.oauth2;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

import com.linecorp.armeria.client.WebClient;
import com.linecorp.armeria.common.AggregatedHttpResponse;
import com.linecorp.armeria.common.HttpResponse;
import com.linecorp.armeria.common.HttpStatus;
import com.linecorp.armeria.common.MediaType;
import com.linecorp.armeria.common.auth.AuthToken;
import com.linecorp.armeria.server.Server;
import com.linecorp.armeria.server.ServerBuilder;
import com.linecorp.armeria.spring.ArmeriaServerConfigurator;
import com.linecorp.armeria.spring.OAuth2Config;
import com.linecorp.armeria.testing.junit5.server.ServerExtension;

class OAuth2SpringBootTest {

    @Nested
    @SpringBootTest(webEnvironment = WebEnvironment.NONE)
    class BasicTests {

        @Autowired(required = false)
        private OAuth2Config oauth2Config;

        @Autowired
        private Server server;

        @SpringBootApplication
        static class TestConfiguration {

            @Bean
            public ArmeriaServerConfigurator armeriaServerConfigurator() {
                return sb -> {
                    sb.service("/test", (ctx, req) -> {
                        return HttpResponse.of(HttpStatus.OK, MediaType.PLAIN_TEXT_UTF_8, "OK");
                    });
                };
            }
        }

        @Test
        void testSpringBootStartsSuccessfully() {
            assertThat(server).isNotNull();
            assertThat(server.activeLocalPort()).isGreaterThan(0);
        }

        @Test
        void testOAuth2ConfigNotLoadedWithoutConfiguration() {
            assertThat(oauth2Config).isNull();
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = WebEnvironment.DEFINED_PORT)
    @TestPropertySource(properties = {
            "server.port=0",
            "armeria.ports[0].port=0",
            "armeria.ports[0].protocol=HTTP"
    })
    class FunctionalTests {

        private static final String VALID_TOKEN = "valid-test-token-12345";
        private static final String READ_ONLY_TOKEN = "readonly-test-token-67890";
        private static final String INVALID_TOKEN = "invalid-test-token";

        @RegisterExtension
        static ServerExtension authServer = new ServerExtension() {
            @Override
            protected void configure(ServerBuilder sb) throws Exception {
                sb.service("/introspect/token/", (ctx, req) -> {
                    return HttpResponse.of(req.aggregate().thenApply(aggregated -> {
                        final String body = aggregated.contentUtf8();

                        final String token;
                        if (body.contains("token=")) {
                            token = body.substring(body.indexOf("token=") + 6)
                                       .split("&")[0];
                        } else {
                            token = "";
                        }

                        final String jsonResponse;
                        if (VALID_TOKEN.equals(token)) {
                            jsonResponse = "{" +
                                         "\"active\": true," +
                                         "\"scope\": \"read write\"," +
                                         "\"client_id\": \"test_client\"," +
                                         "\"token_type\": \"Bearer\"" +
                                         "}";
                        } else if (READ_ONLY_TOKEN.equals(token)) {
                            jsonResponse = "{" +
                                         "\"active\": true," +
                                         "\"scope\": \"read\"," +
                                         "\"client_id\": \"test_client\"," +
                                         "\"token_type\": \"Bearer\"" +
                                         "}";
                        } else {
                            jsonResponse = "{\"active\": false}";
                        }

                        return HttpResponse.of(HttpStatus.OK, MediaType.JSON_UTF_8, jsonResponse);
                    }));
                });
            }
        };

        @DynamicPropertySource
        static void registerProperties(DynamicPropertyRegistry registry) {
            registry.add("armeria.oauth2.introspection-uri",
                         () -> authServer.httpUri() + "/introspect/token/");
            registry.add("armeria.oauth2.client-id", () -> "test_server");
            registry.add("armeria.oauth2.client-secret", () -> "server_secret");
            registry.add("armeria.oauth2.realm", () -> "test-realm");
            registry.add("armeria.oauth2.access-token-type", () -> "Bearer");
            registry.add("armeria.oauth2.permitted-scopes", () -> "read,write");
        }

        @Autowired
        private Server server;

        @SpringBootApplication
        static class TestConfiguration {

            @Bean
            public ArmeriaServerConfigurator armeriaServerConfigurator() {
                return sb -> {
                    sb.service("/api/data", (ctx, req) -> {
                        return HttpResponse.of(HttpStatus.OK, MediaType.PLAIN_TEXT_UTF_8, "data");
                    });
                };
            }
        }

        @Test
        void testEndpointRequiresAuthentication() {
            final WebClient client = WebClient.of("http://127.0.0.1:" + server.activeLocalPort());
            final AggregatedHttpResponse response = client.get("/api/data").aggregate().join();
            assertThat(response.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        @Test
        void testEndpointWithValidToken() {
            final WebClient client = WebClient.builder("http://127.0.0.1:" + server.activeLocalPort())
                    .auth(AuthToken.ofOAuth2(VALID_TOKEN))
                    .build();
            final AggregatedHttpResponse response = client.get("/api/data").aggregate().join();
            assertThat(response.status()).isEqualTo(HttpStatus.OK);
            assertThat(response.contentUtf8()).isEqualTo("data");
        }

        @Test
        void testEndpointWithInvalidToken() {
            final WebClient client = WebClient.builder("http://127.0.0.1:" + server.activeLocalPort())
                    .auth(AuthToken.ofOAuth2(INVALID_TOKEN))
                    .build();
            final AggregatedHttpResponse response = client.get("/api/data").aggregate().join();
            assertThat(response.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }

        @Test
        void testEndpointWithInsufficientScopes() {
            final WebClient client = WebClient.builder("http://127.0.0.1:" + server.activeLocalPort())
                    .auth(AuthToken.ofOAuth2(READ_ONLY_TOKEN))
                    .build();
            final AggregatedHttpResponse response = client.get("/api/data").aggregate().join();
            assertThat(response.status()).isEqualTo(HttpStatus.FORBIDDEN);
        }

        @Test
        void testSpringBootServerStartsWithOAuth2() {
            assertThat(server).isNotNull();
            assertThat(server.activeLocalPort()).isGreaterThan(0);
        }
    }
}
