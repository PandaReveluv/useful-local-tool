package com.localtool.api;

/**
 * One run of tokens sharing the same diff status.
 *
 * @param type how this segment relates between the two texts
 * @param text the verbatim source text of this segment, whitespace preserved
 */
public record DiffSegment(DiffType type, String text) {

    public enum DiffType {
        /** Present in both texts. */
        EQUAL,
        /** Present only in the right (modified) text. */
        ADDED,
        /** Present only in the left (original) text. */
        REMOVED
    }
}