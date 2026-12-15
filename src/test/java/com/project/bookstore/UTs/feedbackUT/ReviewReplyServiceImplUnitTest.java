package com.project.bookstore.UTs.feedbackUT;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.ReviewReply;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.ReviewReplyRepository;
import com.project.bookstore.service.FeedbackService;
import com.project.bookstore.service.ReviewReplyServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link ReviewReplyServiceImpl}: who may change or delete a reply, the
 * 15-minute edit window, what a reply's text may be, and how replies are grouped by review.
 * The repository and FeedbackService are mocked; the clock is fixed at {@link #NOW}.
 */
@ExtendWith(MockitoExtension.class)
class ReviewReplyServiceImplUnitTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 12, 0);
    private static final Long REVIEWER_ID = 5L;
    private static final Long AUTHOR_ID = 7L;
    private static final Long OTHER_USER_ID = 8L;
    private static final Long BOOK_ID = 3L;
    private static final Long REPLY_ID = 40L;

    @Mock
    private ReviewReplyRepository reviewReplyRepository;

    @Mock
    private FeedbackService feedbackService;

    private ReviewReplyServiceImpl replyService;

    @BeforeEach
    void setUp() {
        final var clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        replyService = new ReviewReplyServiceImpl(reviewReplyRepository, feedbackService, clock);
    }

    // --- posting

    @Test
    void addReply_savesTheTrimmedText_withTheAuthorTheReviewAndTheTime() {
        final var review = review(REVIEWER_ID);
        final var author = user(AUTHOR_ID);
        when(feedbackService.findReview(REVIEWER_ID, BOOK_ID)).thenReturn(Optional.of(review));
        when(reviewReplyRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = replyService.addReply(author, REVIEWER_ID, BOOK_ID, "  Agreed!  ");

        assertThat(saved.getText()).isEqualTo("Agreed!");
        assertThat(saved.getAuthor()).isSameAs(author);
        assertThat(saved.getReview()).isSameAs(review);
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getEditedAt()).isNull();
    }

    @Test
    void addReply_isRefused_whenTheTextIsBlank() {
        assertThatThrownBy(() -> replyService.addReply(user(AUTHOR_ID), REVIEWER_ID, BOOK_ID, "   "))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("Write something");
        verify(reviewReplyRepository, never()).save(any());
    }

    @Test
    void addReply_isRefused_whenTheTextIsLongerThan1000Characters() {
        assertThatThrownBy(() -> replyService.addReply(user(AUTHOR_ID), REVIEWER_ID, BOOK_ID, "a".repeat(1001)))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("1000");
        verify(reviewReplyRepository, never()).save(any());
    }

    @Test
    void addReply_acceptsExactly1000Characters() {
        when(feedbackService.findReview(REVIEWER_ID, BOOK_ID)).thenReturn(Optional.of(review(REVIEWER_ID)));
        when(reviewReplyRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(replyService.addReply(user(AUTHOR_ID), REVIEWER_ID, BOOK_ID, "a".repeat(1000)).getText())
                .hasSize(1000);
    }

    @Test
    void addReply_isRefused_whenTheReviewDoesNotExist() {
        when(feedbackService.findReview(REVIEWER_ID, BOOK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> replyService.addReply(user(AUTHOR_ID), REVIEWER_ID, BOOK_ID, "Hi"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- editing: the author only, within 15 minutes

    @Test
    void editReply_changesTheText_andNotesWhen_withinTheWindow() {
        final var reply = reply(AUTHOR_ID, NOW.minusMinutes(14));
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply));
        when(reviewReplyRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        final var edited = replyService.editReply(REPLY_ID, AUTHOR_ID, " Fixed the typo ");

        assertThat(edited.getText()).isEqualTo("Fixed the typo");
        assertThat(edited.getEditedAt()).isEqualTo(NOW);
    }

    @Test
    void editReply_isAllowed_atExactly15Minutes() {
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply(AUTHOR_ID, NOW.minusMinutes(15))));
        when(reviewReplyRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(replyService.editReply(REPLY_ID, AUTHOR_ID, "still in time").getText()).isEqualTo("still in time");
    }

    @Test
    void editReply_isRefused_after15Minutes() {
        final var reply = reply(AUTHOR_ID, NOW.minusMinutes(15).minusSeconds(1));
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply));

        assertThatThrownBy(() -> replyService.editReply(REPLY_ID, AUTHOR_ID, "too late"))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("15 minutes");
        assertThat(reply.getText()).isEqualTo("original");
        verify(reviewReplyRepository, never()).save(any());
    }

    @Test
    void editReply_isRefused_forAnotherUser_evenWithinTheWindow() {
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply(AUTHOR_ID, NOW)));

        assertThatThrownBy(() -> replyService.editReply(REPLY_ID, OTHER_USER_ID, "not mine"))
                .isInstanceOf(AccessDeniedException.class);
        verify(reviewReplyRepository, never()).save(any());
    }

    @Test
    void canEdit_isTrueOnlyForTheAuthor_withinTheWindow() {
        assertThat(replyService.canEdit(reply(AUTHOR_ID, NOW.minusMinutes(5)), AUTHOR_ID)).isTrue();
        assertThat(replyService.canEdit(reply(AUTHOR_ID, NOW.minusMinutes(5)), OTHER_USER_ID)).isFalse();
        assertThat(replyService.canEdit(reply(AUTHOR_ID, NOW.minusMinutes(16)), AUTHOR_ID)).isFalse();
    }

    @Test
    void findEditableIds_keepsOnlyTheViewersRecentReplies() {
        final var recentOwn = reply(AUTHOR_ID, NOW.minusMinutes(1));
        recentOwn.setId(1L);
        final var oldOwn = reply(AUTHOR_ID, NOW.minusHours(1));
        oldOwn.setId(2L);
        final var recentOther = reply(OTHER_USER_ID, NOW.minusMinutes(1));
        recentOther.setId(3L);

        assertThat(replyService.findEditableIds(List.of(recentOwn, oldOwn, recentOther), AUTHOR_ID))
                .containsExactly(1L);
    }

    // --- deleting: the author or an admin

    @Test
    void deleteReply_isAllowed_forTheAuthor_evenAfterTheEditWindow() {
        final var reply = reply(AUTHOR_ID, NOW.minusDays(30));
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply));

        replyService.deleteReply(REPLY_ID, AUTHOR_ID, false);

        verify(reviewReplyRepository).delete(reply);
    }

    @Test
    void deleteReply_isAllowed_forAnAdmin() {
        final var reply = reply(AUTHOR_ID, NOW);
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply));

        replyService.deleteReply(REPLY_ID, OTHER_USER_ID, true);

        verify(reviewReplyRepository).delete(reply);
    }

    @Test
    void deleteReply_isRefused_forAnotherUser() {
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.of(reply(AUTHOR_ID, NOW)));

        assertThatThrownBy(() -> replyService.deleteReply(REPLY_ID, OTHER_USER_ID, false))
                .isInstanceOf(AccessDeniedException.class);
        verify(reviewReplyRepository, never()).delete(any());
    }

    @Test
    void deleteReply_isRefused_whenTheReplyDoesNotExist() {
        when(reviewReplyRepository.findById(REPLY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> replyService.deleteReply(REPLY_ID, AUTHOR_ID, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- grouping for the book page

    @Test
    void findRepliesByReviewer_groupsRepliesUnderTheirReview_andGivesEveryReviewerAnEntry() {
        final var toFirst = replyTo(REVIEWER_ID);
        final var alsoToFirst = replyTo(REVIEWER_ID);
        when(reviewReplyRepository.findRepliesTo(BOOK_ID, List.of(REVIEWER_ID, OTHER_USER_ID)))
                .thenReturn(List.of(toFirst, alsoToFirst));

        final var byReviewer = replyService.findRepliesByReviewer(BOOK_ID, List.of(REVIEWER_ID, OTHER_USER_ID));

        assertThat(byReviewer.get(REVIEWER_ID)).containsExactly(toFirst, alsoToFirst);
        assertThat(byReviewer.get(OTHER_USER_ID)).isEmpty();
    }

    @Test
    void findRepliesByReviewer_doesNotQuery_whenNoReviewsAreShown() {
        assertThat(replyService.findRepliesByReviewer(BOOK_ID, List.of())).isEmpty();
        verifyNoInteractions(reviewReplyRepository);
    }

    private static User user(Long id) {
        final var user = new User();
        user.setId(id);
        return user;
    }

    private static Feedback review(Long reviewerId) {
        final var review = new Feedback();
        review.setUser(user(reviewerId));
        return review;
    }

    private static ReviewReply reply(Long authorId, LocalDateTime createdAt) {
        final var reply = new ReviewReply();
        reply.setId(REPLY_ID);
        reply.setAuthor(user(authorId));
        reply.setReview(review(REVIEWER_ID));
        reply.setText("original");
        reply.setCreatedAt(createdAt);
        return reply;
    }

    private static ReviewReply replyTo(Long reviewerId) {
        final var reply = reply(AUTHOR_ID, NOW);
        reply.setReview(review(reviewerId));
        return reply;
    }
}
