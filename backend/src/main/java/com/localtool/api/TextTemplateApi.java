package com.localtool.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Request and response bodies for the text-template endpoints.
 */
public final class TextTemplateApi {

    private TextTemplateApi() {
    }

    /**
     * Request body for creating or updating a template.
     *
     * @param title   the title, trimmed by the server; required, 1-100 characters
     * @param content the body; required, non-blank, with well-formed placeholders
     */
    public record SaveRequest(String title, String content) {
    }

    /**
     * Response body for a template.
     *
     * @param id        the template identifier
     * @param title     the title as stored, preserving the user's casing
     * @param content   the body as stored
     * @param variables the unique placeholder names in order of first appearance
     */
    public record TemplateResponse(UUID id, String title, String content, List<String> variables) {
    }

    /**
     * Request body for rendering a template.
     *
     * @param values a value for every placeholder and nothing else
     */
    public record RenderRequest(Map<String, String> values) {
    }

    /**
     * Response body for a rendered template.
     *
     * @param result the rendered text
     */
    public record RenderResponse(String result) {
    }

    /**
     * Error body returned for all failed requests.
     *
     * @param error a human-readable description of the failure
     */
    public record ErrorResponse(String error) {
    }
}