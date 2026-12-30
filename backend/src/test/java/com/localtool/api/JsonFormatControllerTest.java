package com.localtool.api;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class JsonFormatControllerTest {

    @Autowired
    private RestTestClient restTemplate;

    @Test
    void formatsValidJsonWithTwoSpaceIndentation() {
        restTemplate.post().uri("/api/json-format")
                .body(new JsonFormatRequest("{\"a\":1}"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.formattedJson").value(v -> assertThat((String) v).contains("  \"a\""))
                .jsonPath("$.error").value(Assertions::assertNull);
    }

    @Test
    void invalidJsonReturnsBadRequestWithMessage() {
        restTemplate.post().uri("/api/json-format")
                .body(new JsonFormatRequest("{\"a\":"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.formattedJson").value(Assertions::assertNull)
                .jsonPath("$.error").value(Assertions::assertNotNull);
    }

    @Test
    void emptyInputReturnsBadRequest() {
        restTemplate.post().uri("/api/json-format")
                .body(new JsonFormatRequest(""))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.formattedJson").value(Assertions::assertNull)
                .jsonPath("$.error").value(v -> assertThat(v).isEqualTo("Input must not be empty"));
    }

    @Test
    void whitespaceOnlyInputReturnsBadRequest() {
        restTemplate.post().uri("/api/json-format")
                .body(new JsonFormatRequest("   "))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.formattedJson").value(Assertions::assertNull)
                .jsonPath("$.error").value(v -> assertThat(v).isEqualTo("Input must not be empty"));
    }
}