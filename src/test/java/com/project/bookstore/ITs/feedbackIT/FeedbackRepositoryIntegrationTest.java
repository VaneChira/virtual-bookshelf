package com.project.bookstore.ITs.feedbackIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.repository.FeedbackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * FeedbackRepository's queries against the real database. Read-only: they use the reviews
 * seeded in db/init.sql, user 2's on book 1 ("Loved it") and user 1's on book 3 ("Very good").
 * Other tests add reviews of their own but delete them again, so only the seeded ones are relied on.
 */
class FeedbackRepositoryIntegrationTest extends BaseTest {

    private static final long ORIGIN = 1;
    private static final long MYTHOS = 3;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Test
    void findAllByBookId_returnsTheBooksReviews() {
        final var reviews = feedbackRepository.findAllByBookId(ORIGIN);

        assertThat(reviews)
                .extracting(review -> review.getUser().getId(), review -> review.getComment())
                .contains(tuple(2L, "Loved it"));
    }

    @Test
    void findAllByBookId_leavesOutOtherBooksReviews() {
        final var reviews = feedbackRepository.findAllByBookId(MYTHOS);

        assertThat(reviews).isNotEmpty();
        assertThat(reviews).allSatisfy(review -> assertThat(review.getBook().getId()).isEqualTo(MYTHOS));
    }
}
