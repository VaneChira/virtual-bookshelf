package com.project.bookstore.ITs.feedbackIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.ReviewSort;
import com.project.bookstore.repository.FeedbackRepository;
import com.project.bookstore.service.FeedbackService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * FeedbackRepository's queries against the real database.
 * <p>
 * Nothing here relies on the reviews seeded in db/init.sql, because other tests delete some of them.
 * Instead {@link #addTestReviews()}
 * puts five throwaway reviewers (ids from {@link #FIRST_TEST_USER_ID} up) on book 2, which has no
 * seeded reviews, and {@link #removeTestRows()} deletes them again. The orders are checked through
 * FeedbackService, so the Sort it builds is the one MySQL runs (MySQL has no NULLS LAST, which
 * Hibernate has to work around).
 */
class FeedbackRepositoryIntegrationTest extends BaseTest {

    private static final long ORIGIN = 1;
    private static final long SILK_ROADS = 2;

    private static final long FIRST_TEST_USER_ID = 9101;
    // rating and date of each throwaway review; see addTestReviews
    private static final long RATED_4_IN_JANUARY = 9101;
    private static final long UNRATED_IN_MARCH = 9102;
    private static final long RATED_1_IN_FEBRUARY = 9103;
    private static final long RATED_4_IN_FEBRUARY = 9104;
    private static final long RATED_5_IN_FEBRUARY = 9105;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void addTestReviews() {
        addReview(RATED_4_IN_JANUARY, 4, "2024-01-10");
        addReview(UNRATED_IN_MARCH, null, "2024-03-01");
        addReview(RATED_1_IN_FEBRUARY, 1, "2024-02-01");
        addReview(RATED_4_IN_FEBRUARY, 4, "2024-02-01");
        addReview(RATED_5_IN_FEBRUARY, 5, "2024-02-01");
    }

    @AfterEach
    void removeTestRows() {
        jdbcTemplate.update("DELETE FROM feedback WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user WHERE id >= ?", FIRST_TEST_USER_ID);
    }

    @Test
    void findAllByBookId_returnsTheBooksReviews() {
        assertThat(feedbackRepository.findAllByBookId(SILK_ROADS))
                .extracting(review -> review.getUser().getId())
                .contains(RATED_4_IN_JANUARY, UNRATED_IN_MARCH, RATED_1_IN_FEBRUARY, RATED_4_IN_FEBRUARY, RATED_5_IN_FEBRUARY);
    }

    @Test
    void findAllByBookId_leavesOutOtherBooksReviews() {
        assertThat(feedbackRepository.findAllByBookId(ORIGIN))
                .extracting(review -> review.getUser().getId())
                .doesNotContain(RATED_4_IN_JANUARY, UNRATED_IN_MARCH, RATED_1_IN_FEBRUARY, RATED_4_IN_FEBRUARY, RATED_5_IN_FEBRUARY);
    }

    @Test
    void newest_listsTheLatestReviewsFirst_andSameDayReviewsByReviewer() {
        assertThat(reviewers(ReviewSort.NEWEST)).containsExactly(
                UNRATED_IN_MARCH, RATED_1_IN_FEBRUARY, RATED_4_IN_FEBRUARY, RATED_5_IN_FEBRUARY, RATED_4_IN_JANUARY);
    }

    @Test
    void oldest_listsTheEarliestReviewsFirst() {
        assertThat(reviewers(ReviewSort.OLDEST)).containsExactly(
                RATED_4_IN_JANUARY, RATED_1_IN_FEBRUARY, RATED_4_IN_FEBRUARY, RATED_5_IN_FEBRUARY, UNRATED_IN_MARCH);
    }

    @Test
    void highest_listsTheBestRatingsFirst_newestFirstOnATie_andUnratedLast() {
        assertThat(reviewers(ReviewSort.HIGHEST)).containsExactly(
                RATED_5_IN_FEBRUARY, RATED_4_IN_FEBRUARY, RATED_4_IN_JANUARY, RATED_1_IN_FEBRUARY, UNRATED_IN_MARCH);
    }

    @Test
    void lowest_listsTheWorstRatingsFirst_butUnratedStillLast() {
        assertThat(reviewers(ReviewSort.LOWEST)).containsExactly(
                RATED_1_IN_FEBRUARY, RATED_4_IN_FEBRUARY, RATED_4_IN_JANUARY, RATED_5_IN_FEBRUARY, UNRATED_IN_MARCH);
    }

    @Test
    void findOtherReviews_leavesOutTheViewersOwnReview() {
        final var reviews = feedbackService.findOtherReviews(SILK_ROADS, RATED_1_IN_FEBRUARY, ReviewSort.NEWEST, 0);

        assertThat(reviews.getContent())
                .extracting(review -> review.getUser().getId())
                .doesNotContain(RATED_1_IN_FEBRUARY)
                .hasSize(4);
    }

    @Test
    void findByBookIdAndUserIdNot_saysWhetherAnotherPageFollows() {
        final var firstPage = feedbackRepository.findByBookIdAndUserIdNot(SILK_ROADS, 0L, PageRequest.of(0, 3));
        final var secondPage = feedbackRepository.findByBookIdAndUserIdNot(SILK_ROADS, 0L, PageRequest.of(1, 3));

        assertThat(firstPage.getContent()).hasSize(3);
        assertThat(firstPage.hasNext()).isTrue();
        assertThat(secondPage.getContent()).hasSize(2);
        assertThat(secondPage.hasNext()).isFalse();
    }

    @Test
    void countByBookId_countsEveryReview_ratedOrNot() {
        assertThat(feedbackRepository.countByBookId(SILK_ROADS)).isEqualTo(5);
    }

    @Test
    void findAverageRatingByBookId_leavesOutUnratedReviews() {
        // (4 + 1 + 4 + 5) / 4: the unrated review is not counted as a 0
        assertThat(feedbackRepository.findAverageRatingByBookId(SILK_ROADS)).isEqualTo(3.5);
    }

    @Test
    void findAverageRatingByBookId_isNull_whenTheBookHasNoRatedReview() {
        removeTestRows();
        addReview(UNRATED_IN_MARCH, null, "2024-03-01");

        assertThat(feedbackRepository.findAverageRatingByBookId(SILK_ROADS)).isNull();
    }

    /** The throwaway reviewers in the order the first page of reviews lists them (all fit on one page). */
    private List<Long> reviewers(ReviewSort sort) {
        return feedbackService.findOtherReviews(SILK_ROADS, 0L, sort, 0).getContent().stream()
                .map(Feedback::getUser)
                .map(user -> user.getId())
                .filter(id -> id >= FIRST_TEST_USER_ID)
                .toList();
    }

    private void addReview(long userId, Integer rating, String date) {
        jdbcTemplate.update("INSERT INTO user (id, name, last_name, email, password) VALUES (?, ?, ?, ?, ?)",
                userId, "Reviewer", String.valueOf(userId), "reviewer" + userId + "@example.test", "password");
        jdbcTemplate.update("INSERT INTO feedback (user_id, book_id, rating, comment, date) VALUES (?, ?, ?, ?, ?)",
                userId, SILK_ROADS, rating, "Test review", date);
    }
}
