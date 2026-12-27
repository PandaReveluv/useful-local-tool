package com.localtool.api;

import java.util.List;

/**
 * Response body for POST /api/text-compare.
 *
 * @param segments ordered diff segments (EQUAL / ADDED / REMOVED)
 * @param stats    aggregate word/character counts
 */
public record CompareResponse(List<DiffSegment> segments, DiffStats stats) {
}