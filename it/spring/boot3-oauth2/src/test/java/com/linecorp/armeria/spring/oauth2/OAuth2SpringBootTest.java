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

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Bean;

import com.linecorp.armeria.common.HttpResponse;
import com.linecorp.armeria.common.HttpStatus;
import com.linecorp.armeria.common.MediaType;
import com.linecorp.armeria.server.Server;
import com.linecorp.armeria.spring.ArmeriaServerConfigurator;
import com.linecorp.armeria.spring.OAuth2Config;

@SpringBootTest(webEnvironment = WebEnvironment.NONE)
class OAuth2SpringBootTest {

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
