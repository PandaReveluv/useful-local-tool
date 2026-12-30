package com.localtool.text;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class JsonFormatServiceTest {

    private final JsonFormatService service =
            new JsonFormatService(JsonMapper.builder().build());

    @Test
    void nestedValuesUseTwoSpaceIndentationPerLevel() {
        String formatted = service.format("{\"a\":[1,{\"b\":true}]}")
                .replace("\r\n", "\n");

        assertThat(formatted).startsWith("{\n").contains("\n  \"a\"").contains("\n    \"b\"");
    }

    @Test
    void scalarAndNullValuesAreFormatted() {
        assertThat(service.format("42")).isEqualTo("42");
        assertThat(service.format("\"hello\"")).isEqualTo("\"hello\"");
        assertThat(service.format("true")).isEqualTo("true");
        assertThat(service.format("null")).isEqualTo("null");
    }

    @Test
    void nullEmptyAndWhitespaceInputAreRejected() {
        assertThatThrownBy(() -> service.format(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.format(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.format("   \n\t "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void malformedInputThrowsJacksonException() {
        assertThatThrownBy(() -> service.format("{\"a\": }"))
                .isInstanceOf(JacksonException.class);
        assertThatThrownBy(() -> service.format("{"))
                .isInstanceOf(JacksonException.class);
    }

    @Test
    void trailingContentThrowsJacksonException() {
        assertThatThrownBy(() -> service.format("{\"a\":1} trailing"))
                .isInstanceOf(JacksonException.class);
        assertThatThrownBy(() -> service.format("{\"a\":1} {\"b\":2}"))
                .isInstanceOf(JacksonException.class);
    }
}