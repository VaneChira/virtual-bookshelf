package com.project.bookstore.UTs;

import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.FeedbackKey;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The composite ids FeedbackKey (a review) and BookProgressKey (a shelf entry) must be equal by value:
 * Hibernate relies on equals/hashCode to recognise two key objects for the same (user, book) row.
 * FeedbackKey used Object's identity-based versions, so two keys with the same values were "different".
 */
class CompositeKeyEqualityUnitTest {

    @Test
    void feedbackKeys_withTheSameUserAndBook_areEqual_andHashTheSame() {
        final var first = new FeedbackKey(1L, 3L);
        final var second = new FeedbackKey(1L, 3L);

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void feedbackKeys_withADifferentUserOrBook_areNotEqual() {
        final var key = new FeedbackKey(1L, 3L);

        assertThat(key).isNotEqualTo(new FeedbackKey(2L, 3L));
        assertThat(key).isNotEqualTo(new FeedbackKey(1L, 4L));
        assertThat(key).isNotEqualTo(null);
        assertThat(key).isNotEqualTo(new BookProgressKey(1L, 3L)); // same values, different kind of key
    }

    @Test
    void feedbackKey_isFoundInASet_byAnotherKeyWithTheSameValues() {
        final Set<FeedbackKey> keys = new HashSet<>(Set.of(new FeedbackKey(1L, 3L)));

        assertThat(keys).contains(new FeedbackKey(1L, 3L));
    }

    @Test
    void bookProgressKeys_withTheSameUserAndBook_areEqual_andHashTheSame() {
        final var first = new BookProgressKey(1L, 3L);
        final var second = new BookProgressKey(1L, 3L);

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first).isNotEqualTo(new BookProgressKey(1L, 4L));
    }
}
