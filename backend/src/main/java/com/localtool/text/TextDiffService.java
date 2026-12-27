package com.localtool.text;

import com.localtool.api.CompareResponse;
import com.localtool.api.DiffSegment;
import com.localtool.api.DiffStats;
import com.localtool.api.DiffSegment.DiffType;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Computes a word-level diff between two texts using a longest-common-subsequence
 * (LCS) algorithm.
 *
 * <p>Texts are split on whitespace. A prefix/suffix trim is applied first so the
 * O(n*m) LCS table only covers the differing middle portion; adjacent segments of
 * the same type are then merged into single runs.</p>
 */
@Service
public class TextDiffService {

    /**
     * Compares two texts and returns ordered diff segments plus aggregate stats.
     *
     * @param textLeft  original text; null is treated as empty
     * @param textRight modified text; null is treated as empty
     * @return the diff result, never null
     */
    public CompareResponse compare(String textLeft, String textRight) {
        String[] left = tokenize(textLeft);
        String[] right = tokenize(textRight);

        List<DiffSegment> raw = new ArrayList<>();

        // Common prefix.
        int p = 0;
        int maxPrefix = Math.min(left.length, right.length);
        while (p < maxPrefix && left[p].equals(right[p])) {
            p++;
        }

        // Common suffix (not overlapping the prefix).
        int s = 0;
        int maxSuffix = Math.min(left.length - p, right.length - p);
        while (s < maxSuffix && left[left.length - 1 - s].equals(right[right.length - 1 - s])) {
            s++;
        }

        if (p > 0) {
            raw.add(new DiffSegment(DiffType.EQUAL, joinTokens(left, 0, p)));
        }

        // LCS over the differing middles.
        String[] midLeft = subArray(left, p, left.length - s - p);
        String[] midRight = subArray(right, p, right.length - s - p);
        diffMiddle(midLeft, midRight, raw);

        if (s > 0) {
            raw.add(new DiffSegment(DiffType.EQUAL, joinTokens(right, right.length - s, s)));
        }

        List<DiffSegment> segments = mergeAdjacent(raw);
        return new CompareResponse(segments, computeStats(segments));
    }

    /** Splits on whitespace; returns an empty array for null/blank input. */
    private String[] tokenize(String text) {
        if (text == null || text.isBlank()) {
            return new String[0];
        }
        return text.trim().split("\\s+");
    }

    private String[] subArray(String[] source, int from, int length) {
        if (length <= 0) {
            return new String[0];
        }
        String[] result = new String[length];
        System.arraycopy(source, from, result, 0, length);
        return result;
    }

    /**
     * Builds the LCS DP table for the middle portions and backtracks it into a
     * forward-ordered segment list appended to {@code out}.
     */
    private void diffMiddle(String[] left, String[] right, List<DiffSegment> out) {
        int n = left.length;
        int m = right.length;
        if (n == 0 && m == 0) {
            return;
        }
        if (n == 0) {
            out.add(new DiffSegment(DiffType.ADDED, joinTokens(right, 0, m)));
            return;
        }
        if (m == 0) {
            out.add(new DiffSegment(DiffType.REMOVED, joinTokens(left, 0, n)));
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
        List<Op> ops = new ArrayList<>();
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

        // Group consecutive ops of the same type into segments.
        DiffType current = null;
        StringBuilder buffer = new StringBuilder();
        for (Op op : ops) {
            if (op.type() != current) {
                if (current != null) {
                    out.add(new DiffSegment(current, buffer.toString()));
                }
                current = op.type();
                buffer.setLength(0);
            }
            if (!buffer.isEmpty()) {
                buffer.append(' ');
            }
            buffer.append(op.token());
        }
        if (current != null) {
            out.add(new DiffSegment(current, buffer.toString()));
        }
    }

    /** Merges adjacent segments with the same type (defensive; middle diff already merges). */
    private List<DiffSegment> mergeAdjacent(List<DiffSegment> segments) {
        List<DiffSegment> merged = new ArrayList<>();
        for (DiffSegment segment : segments) {
            if (!merged.isEmpty()) {
                DiffSegment last = merged.get(merged.size() - 1);
                if (last.type() == segment.type()) {
                    merged.set(merged.size() - 1,
                            new DiffSegment(last.type(), last.text() + " " + segment.text()));
                    continue;
                }
            }
            merged.add(segment);
        }
        return merged;
    }

    private DiffStats computeStats(List<DiffSegment> segments) {
        int addedWords = 0;
        int removedWords = 0;
        int unchangedWords = 0;
        int addedChars = 0;
        int removedChars = 0;
        int unchangedChars = 0;
        for (DiffSegment segment : segments) {
            String text = segment.text();
            int words = text.isEmpty() ? 0 : text.split(" ").length;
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

    private String joinTokens(String[] tokens, int from, int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < from + length; i++) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(tokens[i]);
        }
        return sb.toString();
    }

    private record Op(DiffType type, String token) {
    }
}