package com.localtool.text;

import org.springframework.stereotype.Service;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.ObjectWriter;

/**
 * Strictly validates and pretty-prints a single JSON value.
 *
 * <p>The input must contain exactly one complete JSON value; trailing content
 * after the value is rejected. Valid output uses two-space indentation via
 * {@link ObjectMapper#writerWithDefaultPrettyPrinter()}. The JSON literal
 * {@code null} is accepted as a value, while null, empty and whitespace-only
 * input is rejected.</p>
 */
@Service
public class JsonFormatService {

    private final ObjectReader reader;
    private final ObjectWriter writer;

    public JsonFormatService(ObjectMapper objectMapper) {
        this.reader = objectMapper.reader()
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.writer = objectMapper.writerWithDefaultPrettyPrinter();
    }

    /**
     * Pretty-prints the given JSON text with two-space indentation.
     *
     * @param json the raw JSON text; must contain exactly one complete JSON value
     * @return the pretty-printed JSON
     * @throws IllegalArgumentException if the input is null, empty or whitespace-only
     * @throws tools.jackson.core.JacksonException if the text is malformed or has trailing content
     */
    public String format(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Input must not be empty");
        }
        return writer.writeValueAsString(reader.readTree(json));
    }
}