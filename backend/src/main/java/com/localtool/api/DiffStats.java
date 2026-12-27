package com.localtool.api;

/**
 * Aggregate word/character counts derived from the diff segments.
 *
 * @param addedWords    number of words only in the right text
 * @param removedWords  number of words only in the left text
 * @param unchangedWords number of words shared by both texts
 * @param addedChars    number of characters in added words
 * @param removedChars  number of characters in removed words
 * @param unchangedChars number of characters in unchanged words
 */
public record DiffStats(
        int addedWords,
        int removedWords,
        int unchangedWords,
        int addedChars,
        int removedChars,
        int unchangedChars) {
}