package com.localtool.text;

import static org.assertj.core.api.Assertions.assertThat;

import com.localtool.api.CompareResponse;
import com.localtool.api.DiffSegment;
import com.localtool.api.DiffSegment.DiffType;
import org.junit.jupiter.api.Test;

class TextDiffServiceTest {

    private final TextDiffService service = new TextDiffService();

    @Test
    void identicalTextsProduceASingleEqualSegment() {
        CompareResponse response = service.compare("the quick brown fox", "the quick brown fox");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "the quick brown fox"));
        assertThat(response.stats().unchangedWords()).isEqualTo(4);
        assertThat(response.stats().unchangedChars()).isEqualTo(19);
        assertThat(response.stats().addedWords()).isZero();
        assertThat(response.stats().removedWords()).isZero();
    }

    @Test
    void pureAdditionIsReportedAsOneAddedSegment() {
        CompareResponse response = service.compare("a b", "a b c d");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "a b"),
                new DiffSegment(DiffType.ADDED, " c d"));
        assertThat(response.stats().addedWords()).isEqualTo(2);
        assertThat(response.stats().removedWords()).isZero();
    }

    @Test
    void pureRemovalIsReportedAsOneRemovedSegment() {
        CompareResponse response = service.compare("a b c d", "a b");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "a b"),
                new DiffSegment(DiffType.REMOVED, " c d"));
        assertThat(response.stats().removedWords()).isEqualTo(2);
        assertThat(response.stats().addedWords()).isZero();
    }

    @Test
    void mixedEditKeepsCommonWordsAndSeparatesChanges() {
        CompareResponse response = service.compare(
                "the quick brown fox", "the quick red fox jumps");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "the quick "),
                new DiffSegment(DiffType.REMOVED, "brown"),
                new DiffSegment(DiffType.ADDED, "red"),
                new DiffSegment(DiffType.EQUAL, " fox"),
                new DiffSegment(DiffType.ADDED, " jumps"));
        assertThat(response.stats().addedWords()).isEqualTo(2);
        assertThat(response.stats().removedWords()).isEqualTo(1);
        assertThat(response.stats().unchangedWords()).isEqualTo(3);
    }

    @Test
    void nullTextsAreTreatedAsEmptyAndWhitespaceIsVerbatim() {
        CompareResponse bothEmpty = service.compare(null, null);
        assertThat(bothEmpty.segments()).isEmpty();
        assertThat(bothEmpty.stats().addedWords()).isZero();
        assertThat(bothEmpty.stats().removedWords()).isZero();
        assertThat(bothEmpty.stats().unchangedWords()).isZero();

        CompareResponse blank = service.compare("   ", null);
        assertThat(blank.segments()).containsExactly(
                new DiffSegment(DiffType.REMOVED, "   "));
        assertThat(blank.stats().removedWords()).isZero();
        assertThat(blank.stats().removedChars()).isEqualTo(3);
    }

    @Test
    void emptyLeftTextMarksEverythingAsAdded() {
        CompareResponse response = service.compare("", "hello world");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.ADDED, "hello world"));
        assertThat(response.stats().addedWords()).isEqualTo(2);
    }

    @Test
    void emptyRightTextMarksEverythingAsRemoved() {
        CompareResponse response = service.compare("hello world", "");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.REMOVED, "hello world"));
        assertThat(response.stats().removedWords()).isEqualTo(2);
    }

    @Test
    void whitespaceOnlyChangeIsPreservedInSegments() {
        CompareResponse response = service.compare("a b", "a  b");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "a"),
                new DiffSegment(DiffType.REMOVED, " "),
                new DiffSegment(DiffType.ADDED, "  "),
                new DiffSegment(DiffType.EQUAL, "b"));
        assertThat(response.stats().addedWords()).isZero();
        assertThat(response.stats().removedWords()).isZero();
        assertThat(response.stats().addedChars()).isEqualTo(2);
        assertThat(response.stats().removedChars()).isEqualTo(1);
    }

    @Test
    void tabAndNewlineChangesAreReportedVerbatim() {
        CompareResponse response = service.compare("line one\nline two", "line one line two");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "line one"),
                new DiffSegment(DiffType.REMOVED, "\n"),
                new DiffSegment(DiffType.ADDED, " "),
                new DiffSegment(DiffType.EQUAL, "line two"));
    }

    @Test
    void statsCountWordsSeparatelyFromCharacters() {
        CompareResponse response = service.compare("a b", "a c");

        assertThat(response.segments()).containsExactly(
                new DiffSegment(DiffType.EQUAL, "a "),
                new DiffSegment(DiffType.REMOVED, "b"),
                new DiffSegment(DiffType.ADDED, "c"));
        assertThat(response.stats().addedWords()).isEqualTo(1);
        assertThat(response.stats().removedWords()).isEqualTo(1);
        assertThat(response.stats().unchangedWords()).isEqualTo(1);
        assertThat(response.stats().addedChars()).isEqualTo(1);
        assertThat(response.stats().removedChars()).isEqualTo(1);
        assertThat(response.stats().unchangedChars()).isEqualTo(2);
    }
}