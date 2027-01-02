package com.localtool.api;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.localtool.api.TextTemplateApi.RenderRequest;
import com.localtool.api.TextTemplateApi.SaveRequest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class TextTemplateControllerTest {

    private static final String BASE_URI = "/api/text-templates";

    @Autowired
    private RestTestClient restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearTable() {
        jdbcTemplate.execute("DELETE FROM text_template");
    }

    @Test
    void emptyListReturnsOkWithEmptyArray() {
        restTemplate.get().uri(BASE_URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void createReturnsCreatedTemplatePreservingTitleCasing() {
        restTemplate.post().uri(BASE_URI)
                .body(new SaveRequest("  Invoice Email  ", "Hello {name}."))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isNotEmpty()
                .jsonPath("$.title").isEqualTo("Invoice Email")
                .jsonPath("$.content").isEqualTo("Hello {name}.")
                .jsonPath("$.variables[0]").isEqualTo("name");
    }

    @Test
    void listReturnsCreatedTemplates() {
        UUID id = createTemplate("Welcome", "Hi {name}");
        restTemplate.get().uri(BASE_URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].id").isEqualTo(id.toString())
                .jsonPath("$[0].title").isEqualTo("Welcome");
    }

    @Test
    void createWithDuplicateTitleReturnsBadRequest() {
        createTemplate("Invoice Email", "Hello {name}.");
        restTemplate.post().uri(BASE_URI)
                .body(new SaveRequest("invoice email", "Different body."))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("A template with this title already exists.");
    }

    @Test
    void createWithInvalidPlaceholderReturnsBadRequest() {
        restTemplate.post().uri(BASE_URI)
                .body(new SaveRequest("Bad", "Hello {9name}."))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Content contains unmatched or malformed braces.");
    }

    @Test
    void repeatedVariableIsReportedOnceInVariables() {
        restTemplate.post().uri(BASE_URI)
                .body(new SaveRequest("Repeated", "{greeting} {name} {greeting} {name} {greeting}"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.variables.length()").isEqualTo(2)
                .jsonPath("$.variables[0]").isEqualTo("greeting")
                .jsonPath("$.variables[1]").isEqualTo("name");
    }

    @Test
    void renderReplacesRepeatedVariablesEverywhere() {
        UUID id = createTemplate("Greeting", "{name}, hello {name}!");
        restTemplate.post().uri(BASE_URI + "/" + id + "/render")
                .body(new RenderRequest(Map.of("name", "Ada")))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result").isEqualTo("Ada, hello Ada!");
    }

    @Test
    void renderWithMissingValueReturnsBadRequest() {
        UUID id = createTemplate("Greeting", "Hi {name}.");
        restTemplate.post().uri(BASE_URI + "/" + id + "/render")
                .body(new RenderRequest(Map.of()))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("A value is missing or blank for {name}.");
    }

    @Test
    void renderWithUnknownValueReturnsBadRequest() {
        UUID id = createTemplate("Greeting", "Hi {name}.");
        restTemplate.post().uri(BASE_URI + "/" + id + "/render")
                .body(new RenderRequest(Map.of("name", "Ada", "extra", "x")))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Unexpected value for unknown placeholder: {extra}.");
    }

    @Test
    void malformedJsonBodyReturnsBadRequest() {
        restTemplate.post().uri(BASE_URI)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"title\": \"Broken\",")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Malformed request body.");
    }

    @Test
    void invalidUuidReturnsBadRequest() {
        restTemplate.put().uri(BASE_URI + "/not-a-uuid")
                .body(new SaveRequest("Title", "Body {name}"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Invalid template id.");
    }

    @Test
    void updateReturnsUpdatedTemplate() {
        UUID id = createTemplate("Old Title", "Old body.");
        restTemplate.put().uri(BASE_URI + "/" + id)
                .body(new SaveRequest("New Title", "New body with {name}"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id.toString())
                .jsonPath("$.title").isEqualTo("New Title")
                .jsonPath("$.content").isEqualTo("New body with {name}")
                .jsonPath("$.variables[0]").isEqualTo("name");
    }

    @Test
    void deleteReturnsNoContentAndRemovesTemplate() {
        UUID id = createTemplate("Doomed", "Bye.");
        restTemplate.delete().uri(BASE_URI + "/" + id)
                .exchange()
                .expectStatus().isNoContent();
        restTemplate.get().uri(BASE_URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void updateMissingIdReturnsNotFound() {
        restTemplate.put().uri(BASE_URI + "/" + UUID.randomUUID())
                .body(new SaveRequest("Title", "Body {name}"))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Template not found.");
    }

    @Test
    void deleteMissingIdReturnsNotFound() {
        restTemplate.delete().uri(BASE_URI + "/" + UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Template not found.");
    }

    @Test
    void renderMissingIdReturnsNotFound() {
        restTemplate.post().uri(BASE_URI + "/" + UUID.randomUUID() + "/render")
                .body(new RenderRequest(Map.of()))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Template not found.");
    }

    private UUID createTemplate(String title, String content) {
        TextTemplateApi.TemplateResponse responseBody = restTemplate.post().uri(BASE_URI)
                .body(new SaveRequest(title, content))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(TextTemplateApi.TemplateResponse.class)
                .returnResult()
                .getResponseBody();
        assert responseBody != null;
        return responseBody
                .id();
    }
}