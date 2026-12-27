package com.localtool.api;

/**
 * Request body for POST /api/text-compare.
 *
 * @param textLeft  the original text (may be null, treated as empty)
 * @param textRight the modified text (may be null, treated as empty)
 */
public record CompareRequest(String textLeft, String textRight) {
}