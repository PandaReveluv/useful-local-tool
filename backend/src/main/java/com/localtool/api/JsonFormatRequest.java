package com.localtool.api;

/**
 * Request body for POST /api/json-format.
 *
 * @param text the JSON document to format (must not be null or blank)
 */
public record JsonFormatRequest(String text) {
}