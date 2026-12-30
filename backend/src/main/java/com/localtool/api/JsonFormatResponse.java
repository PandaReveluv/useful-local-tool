package com.localtool.api;

/**
 * Response body for POST /api/json-format.
 *
 * @param formattedJson the two-space pretty-printed JSON, null when {@code error} is set
 * @param error         a displayable error message for invalid input, null on success
 */
public record JsonFormatResponse(String formattedJson, String error) {
}