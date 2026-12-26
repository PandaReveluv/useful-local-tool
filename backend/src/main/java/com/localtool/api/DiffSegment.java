package com.localtool.api;

/**
 * One run of words sharing the same diff status.
 *
 * @param type how this segment relates between the two texts
 * @param text the words of this segment joined by single spaces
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