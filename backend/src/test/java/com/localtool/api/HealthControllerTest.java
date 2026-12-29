package com.localtool.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class HealthControllerTest {

    @Autowired
    private RestTestClient restTemplate;

    @Test
    void healthEndpointReturnsUp() {
        restTemplate.get().uri("/api/health").exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody().json(
                        "{\"status\":\"UP\"}");
    }
}