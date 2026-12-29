package com.localtool.text;

import com.localtool.api.CompareResponse;
import com.localtool.api.DiffSegment;
import com.localtool.api.DiffStats;
import com.localtool.api.DiffSegment.DiffType;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Computes a whitespace-preserving diff between two texts using a
 * longest-common-subsequence (LCS) algorithm.
 *
 * <p>Texts are tokenized into words, punctuation and whitespace runs, so every
 * character of the inputs is represented by exactly one token. A prefix/suffix
 * trim is applied first so the O(n*m) LCS table only covers the differing
 * middle portion; adjacent operations of the same type are then merged into
 * segments whose text is the verbatim concatenation of their tokens.</p>
 */
@Service
public class TextDiffService {

    /** Word characters, everything non-space, or runs of whitespace. */
    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("[A-Za-z0-9]+|[^\\sA-Za-z0-9]+|\\s+");

    /** Matches exactly the word tokens inside a merged segment text. */
    private static final Pattern WORD_PATTERN = Pattern.compile("[A-Za-z0-9]+");

    /**
     * Compares two texts and returns ordered diff segments plus aggregate stats.
     *
     * @param textLeft  original text; null is treated as empty
     * @param textRight modified text; null is treated as empty
     * @return the diff result, never null
     */
    public CompareResponse compare(String textLeft, String textRight) {
        Token[] left = tokenize(textLeft);
        Token[] right = tokenize(textRight);

        List<Op> ops = new ArrayList<>();

        // Common prefix.
        int p = 0;
        int maxPrefix = Math.min(left.length, right.length);
        while (p < maxPrefix && left[p].equals(right[p])) {
            p++;
        }
        for (int i = 0; i < p; i++) {
            ops.add(new Op(DiffType.EQUAL, left[i]));
        }

        // Common suffix (not overlapping the prefix).
        int s = 0;
        int maxSuffix = Math.min(left.length - p, right.length - p);
        while (s < maxSuffix
                && left[left.length - 1 - s].equals(right[right.length - 1 - s])) {
            s++;
        }

        // LCS over the differing middles.
        Token[] midLeft = subArray(left, p, left.length - s - p);
        Token[] midRight = subArray(right, p, right.length - s - p);
        diffMiddle(midLeft, midRight, ops);

        for (int i = left.length - s; i < left.length; i++) {
            ops.add(new Op(DiffType.EQUAL, left[i]));
        }

        List<DiffSegment> segments = buildSegments(ops);
        return new CompareResponse(segments, computeStats(segments));
    }

    /** Splits into word / punctuation / whitespace tokens; null becomes an empty array. */
    private Token[] tokenize(String text) {
        if (text == null || text.isEmpty()) {
            return new Token[0];
        }
        List<Token> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(text);
        while (matcher.find()) {
            String token = matcher.group();
            tokens.add(new Token(token, Character.isLetterOrDigit(token.charAt(0))));
        }
        return tokens.toArray(new Token[0]);
    }

    private Token[] subArray(Token[] source, int from, int length) {
        if (length <= 0) {
            return new Token[0];
        }
        Token[] result = new Token[length];
        System.arraycopy(source, from, result, 0, length);
        return result;
    }

    /**
     * Fills the LCS DP table for the middle portions and backtracks it into an
     * ordered list of operations appended to {@code ops}.
     */
    private void diffMiddle(Token[] left, Token[] right, List<Op> ops) {
        int n = left.length;
        int m = right.length;
        if (n == 0 && m == 0) {
            return;
        }

        // lcs[i][j] = length of LCS of left[i..] and right[j..]
        int[][] lcs = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                lcs[i][j] = left[i].equals(right[j])
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }

        // Backtrack from (0,0) forward, collecting operations.
        int i = 0;
        int j = 0;
        while (i < n && j < m) {
            if (left[i].equals(right[j])) {
                ops.add(new Op(DiffType.EQUAL, left[i]));
                i++;
                j++;
            } else if (lcs[i + 1][j] >= lcs[i][j + 1]) {
                ops.add(new Op(DiffType.REMOVED, left[i]));
                i++;
            } else {
                ops.add(new Op(DiffType.ADDED, right[j]));
                j++;
            }
        }
        while (i < n) {
            ops.add(new Op(DiffType.REMOVED, left[i]));
            i++;
        }
        while (j < m) {
            ops.add(new Op(DiffType.ADDED, right[j]));
            j++;
        }
    }

    /** Merges consecutive ops of the same type into segments with verbatim text. */
    private List<DiffSegment> buildSegments(List<Op> ops) {
        List<DiffSegment> segments = new ArrayList<>();
        DiffType current = null;
        StringBuilder buffer = new StringBuilder();
        for (Op op : ops) {
            if (current != null && op.type() != current) {
                segments.add(new DiffSegment(current, buffer.toString()));
                buffer.setLength(0);
            }
            current = op.type();
            buffer.append(op.token().text());
        }
        if (current != null) {
            segments.add(new DiffSegment(current, buffer.toString()));
        }
        return segments;
    }

    /**
     * Aggregates stats over segments: {@code *Words} counts word tokens only;
     * {@code *Chars} counts every character, including whitespace.
     */
    private DiffStats computeStats(List<DiffSegment> segments) {
        int addedWords = 0;
        int removedWords = 0;
        int unchangedWords = 0;
        int addedChars = 0;
        int removedChars = 0;
        int unchangedChars = 0;
        for (DiffSegment segment : segments) {
            String text = segment.text();
            Matcher matcher = WORD_PATTERN.matcher(text);
            int words = 0;
            while (matcher.find()) {
                words++;
            }
            int chars = text.length();
            switch (segment.type()) {
                case ADDED -> {
                    addedWords += words;
                    addedChars += chars;
                }
                case REMOVED -> {
                    removedWords += words;
                    removedChars += chars;
                }
                case EQUAL -> {
                    unchangedWords += words;
                    unchangedChars += chars;
                }
            }
        }
        return new DiffStats(addedWords, removedWords, unchangedWords,
                addedChars, removedChars, unchangedChars);
    }

    /** One indivisible piece of text: a word run, punctuation run, or whitespace run. */
    private record Token(String text, boolean isWord) {
    }

    /** A single diff operation applied to one token. */
    private record Op(DiffType type, Token token) {
    }
}