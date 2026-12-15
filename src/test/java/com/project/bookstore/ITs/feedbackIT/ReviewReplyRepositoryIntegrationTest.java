package com.project.bookstore.ITs.feedbackIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.ReviewReply;
import com.project.bookstore.repository.ReviewReplyRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ReviewReplyRepository and the review_reply table against the real database. Everything here
 * is throwaway: reviewers with ids from {@link #FIRST_TEST_USER_ID} up, their reviews on books 2
 * and 3, and replies to them, all deleted again by {@link #removeTestRows()}.
 */
class ReviewReplyRepositoryIntegrationTest extends BaseTest {

    private static final long SILK_ROADS = 2;
    private static final long MYTHOS = 3;

    private static final long FIRST_TEST_USER_ID = 9201;
    private static final long ALICE = 9201;
    private static final long BOB = 9202;
    private static final long CAROL = 9203;

    @Autowired
    private ReviewReplyRepository reviewReplyRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void addTestRows() {
        addUser(ALICE);
        addUser(BOB);
        addUser(CAROL);
        addReview(ALICE, SILK_ROADS);
        addReview(BOB, SILK_ROADS);
        addReview(ALICE, MYTHOS);
    }

    @AfterEach
    void removeTestRows() {
        jdbcTemplate.update("DELETE FROM review_reply WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM feedback WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user WHERE id >= ?", FIRST_TEST_USER_ID);
    }

    @Test
    void findRepliesTo_returnsTheRepliesToThoseReviews_oldestFirst() {
        addReply(ALICE, SILK_ROADS, CAROL, "second", "2024-05-01 10:05:00");
        addReply(ALICE, SILK_ROADS, BOB, "first", "2024-05-01 10:00:00");
        addReply(BOB, SILK_ROADS, CAROL, "to Bob", "2024-05-01 11:00:00");

        assertThat(reviewReplyRepository.findRepliesTo(SILK_ROADS, List.of(ALICE, BOB)))
                .extracting(ReviewReply::getText)
                .containsExactly("first", "second", "to Bob");
    }

    @Test
    void findRepliesTo_leavesOutOtherReviewersAndOtherBooks() {
        addReply(ALICE, SILK_ROADS, CAROL, "on Alice's Silk Roads review", "2024-05-01 10:00:00");
        addReply(BOB, SILK_ROADS, CAROL, "on Bob's review", "2024-05-01 10:00:00");
        addReply(ALICE, MYTHOS, CAROL, "on Alice's Mythos review", "2024-05-01 10:00:00");

        assertThat(reviewReplyRepository.findRepliesTo(SILK_ROADS, List.of(ALICE)))
                .extracting(ReviewReply::getText)
                .containsExactly("on Alice's Silk Roads review");
    }

    @Test
    void findRepliesTo_mapsTheReviewAndTheAuthor() {
        addReply(ALICE, SILK_ROADS, CAROL, "hello", "2024-05-01 10:00:00");

        final var reply = reviewReplyRepository.findRepliesTo(SILK_ROADS, List.of(ALICE)).get(0);

        assertThat(reply.getReview().getUser().getId()).isEqualTo(ALICE);
        assertThat(reply.getReview().getBook().getId()).isEqualTo(SILK_ROADS);
        assertThat(reply.getAuthor().getId()).isEqualTo(CAROL);
        assertThat(reply.getEditedAt()).isNull();
    }

    @Test
    void deletingAReview_deletesItsReplies() {
        addReply(ALICE, SILK_ROADS, CAROL, "will go", "2024-05-01 10:00:00");
        addReply(BOB, SILK_ROADS, CAROL, "stays", "2024-05-01 10:00:00");

        jdbcTemplate.update("DELETE FROM feedback WHERE user_id = ? AND book_id = ?", ALICE, SILK_ROADS);

        assertThat(reviewReplyRepository.findRepliesTo(SILK_ROADS, List.of(ALICE, BOB)))
                .extracting(ReviewReply::getText)
                .containsExactly("stays");
    }

    private void addUser(long id) {
        jdbcTemplate.update("INSERT INTO user (id, name, last_name, email, password) VALUES (?, ?, ?, ?, ?)",
                id, "Reader", String.valueOf(id), "reader" + id + "@example.test", "password");
    }

    private void addReview(long reviewerId, long bookId) {
        jdbcTemplate.update("INSERT INTO feedback (user_id, book_id, rating, comment, date) VALUES (?, ?, ?, ?, ?)",
                reviewerId, bookId, 4, "Test review", "2024-04-01");
    }

    private void addReply(long reviewerId, long bookId, long authorId, String text, String createdAt) {
        jdbcTemplate.update("INSERT INTO review_reply (review_user_id, review_book_id, user_id, text, created_at) "
                + "VALUES (?, ?, ?, ?, ?)", reviewerId, bookId, authorId, text, createdAt);
    }
}
