/*
 * Copyright 2025 LY Corporation
 *
 * LY Corporation licenses this file to you under the Apache License,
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

import static com.linecorp.armeria.server.athenz.AthenzDocker.ADMIN_ROLE;
import static com.linecorp.armeria.server.athenz.AthenzDocker.TEST_DOMAIN_NAME;
import static com.linecorp.armeria.server.athenz.AthenzDocker.TEST_SERVICE;
import static com.linecorp.armeria.server.athenz.AthenzDocker.USER_ROLE;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.testcontainers.junit.jupiter.EnabledIfDockerAvailable;

import com.linecorp.armeria.client.BlockingWebClient;
import com.linecorp.armeria.client.WebClient;
import com.linecorp.armeria.common.AggregatedHttpResponse;
import com.linecorp.armeria.common.HttpHeaderNames;
import com.linecorp.armeria.common.HttpResponse;
import com.linecorp.armeria.common.HttpStatus;
import com.linecorp.armeria.common.MediaType;
import com.linecorp.armeria.common.athenz.TokenType;
import com.linecorp.armeria.server.ServerBuilder;
import com.linecorp.armeria.server.ServerListener;
import com.linecorp.armeria.server.athenz.AthenzExtension;
import com.linecorp.armeria.server.athenz.AthenzPolicyConfig;
import com.linecorp.armeria.server.athenz.AthenzService;
import com.linecorp.armeria.testing.junit5.server.ServerExtension;

import io.netty.util.AsciiString;

@EnabledIfDockerAvailable
class AthenzClientCustomHeaderTest {

    private static final AsciiString CUSTOM_HEADER_NAME = AsciiString.of("X-Custom-Auth");

    @Order(1)
    @RegisterExtension
    static final AthenzExtension athenzExtension = new AthenzExtension();

    @Order(2)
    @RegisterExtension
    static ServerExtension server = new ServerExtension() {
        @Override
        protected void configure(ServerBuilder sb) {
            final ZtsBaseClient ztsBaseClient = athenzExtension.newZtsBaseClient(TEST_SERVICE);
            sb.serverListener(ServerListener.builder()
                                            .whenStopped(s -> ztsBaseClient.close())
                                            .build());

            sb.service("/custom-header", (ctx, req) -> {
                final String customAuth = req.headers().get(CUSTOM_HEADER_NAME, "");
                if (!customAuth.isEmpty()) {
                    return HttpResponse.of("CustomHeader " + customAuth);
                }
                final String authorization = req.headers().get(HttpHeaderNames.AUTHORIZATION, "");
                if (!authorization.isEmpty()) {
                    return HttpResponse.of("Authorization " + authorization);
                }
                final String yahooAuth = req.headers().get(HttpHeaderNames.YAHOO_ROLE_AUTH, "");
                if (!yahooAuth.isEmpty()) {
                    return HttpResponse.of("YahooRoleAuth " + yahooAuth);
                }
                final String athenzAuth = req.headers().get(HttpHeaderNames.ATHENZ_ROLE_AUTH, "");
                if (!athenzAuth.isEmpty()) {
                    return HttpResponse.of("AthenzRoleAuth " + athenzAuth);
                }
                return HttpResponse.of(HttpStatus.BAD_REQUEST, MediaType.PLAIN_TEXT_UTF_8,
                                       "No auth header found");
            });

            sb.service("/default-header", (ctx, req) -> {
                final String authorization = req.headers().get(HttpHeaderNames.AUTHORIZATION, "");
                if (!authorization.isEmpty()) {
                    return HttpResponse.of("Authorization " + authorization);
                }
                final String yahooAuth = req.headers().get(HttpHeaderNames.YAHOO_ROLE_AUTH, "");
                if (!yahooAuth.isEmpty()) {
                    return HttpResponse.of("YahooRoleAuth " + yahooAuth);
                }
                final String athenzAuth = req.headers().get(HttpHeaderNames.ATHENZ_ROLE_AUTH, "");
                if (!athenzAuth.isEmpty()) {
                    return HttpResponse.of("AthenzRoleAuth " + athenzAuth);
                }
                return HttpResponse.of(HttpStatus.BAD_REQUEST, MediaType.PLAIN_TEXT_UTF_8,
                                       "No auth header found");
            });

            sb.decorator("/default-header", AthenzService.builder(ztsBaseClient)
                                                         .action("obtain")
                                                         .resource("files")
                                                         .policyConfig(new AthenzPolicyConfig(TEST_DOMAIN_NAME))
                                                         .newDecorator());
        }
    };

    @EnumSource(TokenType.class)
    @ParameterizedTest
    void testCustomHeaderName(TokenType tokenType) {
        try (ZtsBaseClient ztsBaseClient = athenzExtension.newZtsBaseClient(TEST_SERVICE)) {
            final BlockingWebClient client =
                    WebClient.builder(server.httpUri())
                             .decorator(AthenzClient.newDecorator(ztsBaseClient, TEST_DOMAIN_NAME,
                                                                  ADMIN_ROLE, tokenType,
                                                                  CUSTOM_HEADER_NAME))
                             .responseTimeoutMillis(0)
                             .build()
                             .blocking();

            final AggregatedHttpResponse response = client.get("/custom-header");
            assertThat(response.status()).isEqualTo(HttpStatus.OK);
            assertThat(response.contentUtf8()).startsWith("CustomHeader ");
        }
    }

    @EnumSource(TokenType.class)
    @ParameterizedTest
    void testDefaultHeaderName(TokenType tokenType) {
        try (ZtsBaseClient ztsBaseClient = athenzExtension.newZtsBaseClient(TEST_SERVICE)) {
            final BlockingWebClient client =
                    WebClient.builder(server.httpUri())
                             .decorator(AthenzClient.newDecorator(ztsBaseClient, TEST_DOMAIN_NAME,
                                                                  USER_ROLE, tokenType))
                             .responseTimeoutMillis(0)
                             .build()
                             .blocking();

            final AggregatedHttpResponse response = client.get("/default-header");
            assertThat(response.status()).isEqualTo(HttpStatus.OK);
            switch (tokenType) {
                case YAHOO_ROLE_TOKEN:
                    assertThat(response.contentUtf8()).startsWith("YahooRoleAuth ");
                    break;
                case ATHENZ_ROLE_TOKEN:
                    assertThat(response.contentUtf8()).startsWith("AthenzRoleAuth ");
                    break;
                case ACCESS_TOKEN:
                    assertThat(response.contentUtf8()).startsWith("Authorization ");
                    break;
            }
        }
    }
}
