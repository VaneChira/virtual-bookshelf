package com.project.bookstore.UTs.feedbackUT;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.model.ReviewSort;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.FeedbackRepository;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.FeedbackServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link FeedbackServiceImpl}: who may delete a review, what a new review is
 * filled in with, and how the average rating is worked out. Repositories are mocked.
 */
@ExtendWith(MockitoExtension.class)
class FeedbackServiceImplUnitTest {

    private static final Long AUTHOR_ID = 7L;
    private static final Long OTHER_USER_ID = 8L;
    private static final Long BOOK_ID = 3L;
    private static final FeedbackKey KEY = new FeedbackKey(AUTHOR_ID, BOOK_ID);

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private BookService bookService;

    @InjectMocks
    private FeedbackServiceImpl feedbackService;

    @Test
    void deleteReview_letsTheAuthorDeleteTheirOwnReview() {
        final var review = new Feedback();
        when(feedbackRepository.findById(KEY)).thenReturn(Optional.of(review));

        feedbackService.deleteReview(KEY, AUTHOR_ID, false);

        verify(feedbackRepository).delete(review);
    }

    @Test
    void deleteReview_letsAnAdminDeleteSomeoneElsesReview() {
        final var review = new Feedback();
        when(feedbackRepository.findById(KEY)).thenReturn(Optional.of(review));

        feedbackService.deleteReview(KEY, OTHER_USER_ID, true);

        verify(feedbackRepository).delete(review);
    }

    @Test
    void deleteReview_refusesAnotherUsersReview_forANonAdmin() {
        assertThatThrownBy(() -> feedbackService.deleteReview(KEY, OTHER_USER_ID, false))
                .isInstanceOf(AccessDeniedException.class);
        verify(feedbackRepository, never()).delete(any());
    }

    @Test
    void deleteReview_failsWhenTheKeyIsIncomplete() {
        assertThatThrownBy(() -> feedbackService.deleteReview(new FeedbackKey(AUTHOR_ID, null), AUTHOR_ID, false))
                .isInstanceOf(InvalidInputException.class);
        verify(feedbackRepository, never()).delete(any());
    }

    @Test
    void deleteReview_failsWhenThereIsNoSuchReview() {
        when(feedbackRepository.findById(KEY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> feedbackService.deleteReview(KEY, AUTHOR_ID, false))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(feedbackRepository, never()).delete(any());
    }

    @Test
    void addReview_fillsInTheUserTheBookAndTodaysDate() {
        final var user = new User();
        user.setId(AUTHOR_ID);
        final var book = new Book();
        book.setId(BOOK_ID);
        when(bookService.findBookById(BOOK_ID)).thenReturn(book);
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(invocation -> invocation.getArgument(0));
        final var review = new Feedback();
        review.setRating(4);

        final var saved = feedbackService.addReview(user, BOOK_ID, review);

        assertThat(saved.getFeedbackKey()).isEqualTo(KEY);
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getBook()).isSameAs(book);
        assertThat(saved.getDate()).isEqualTo(LocalDate.now());
        assertThat(saved.getRating()).isEqualTo(4);
    }

    @Test
    void averageRating_leavesOutReviewsWithoutARating() {
        final var average = feedbackService.averageRating(List.of(rated(5), rated(2), rated(null)));

        assertThat(average).isEqualTo(3.5);
    }

    @Test
    void averageRating_isNull_whenNothingIsRated() {
        assertThat(feedbackService.averageRating(List.of())).isNull();
        assertThat(feedbackService.averageRating(List.of(rated(null)))).isNull();
    }

    private static Feedback rated(Integer rating) {
        final var feedback = new Feedback();
        feedback.setRating(rating);
        return feedback;
    }

    @Test
    void findOtherReviews_asksForFiveReviews_leavingOutTheViewersOwn() {
        final var pageable = requestedPage(ReviewSort.NEWEST, 2);

        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(5);
    }

    @Test
    void findOtherReviews_startsAtTheFirstPage_whenANegativePageIsAskedFor() {
        assertThat(requestedPage(ReviewSort.NEWEST, -3).getPageNumber()).isZero();
    }

    @Test
    void findOtherReviews_sortsNewestFirst_thenByReviewer() {
        assertThat(orders(ReviewSort.NEWEST)).containsExactly(
                Sort.Order.desc("date"), Sort.Order.asc("feedbackKey.userId"));
    }

    @Test
    void findOtherReviews_sortsOldestFirst_thenByReviewer() {
        assertThat(orders(ReviewSort.OLDEST)).containsExactly(
                Sort.Order.asc("date"), Sort.Order.asc("feedbackKey.userId"));
    }

    @Test
    void findOtherReviews_sortsHighestRatingFirst_withUnratedReviewsLast() {
        assertThat(orders(ReviewSort.HIGHEST)).containsExactly(
                Sort.Order.desc("rating").nullsLast(), Sort.Order.desc("date"), Sort.Order.asc("feedbackKey.userId"));
    }

    @Test
    void findOtherReviews_sortsLowestRatingFirst_withUnratedReviewsLast() {
        assertThat(orders(ReviewSort.LOWEST)).containsExactly(
                Sort.Order.asc("rating").nullsLast(), Sort.Order.desc("date"), Sort.Order.asc("feedbackKey.userId"));
    }

    /** The page request findOtherReviews hands to the repository for the viewer AUTHOR_ID. */
    private Pageable requestedPage(ReviewSort sort, int page) {
        final var captor = ArgumentCaptor.forClass(Pageable.class);
        when(feedbackRepository.findByBookIdAndUserIdNot(any(), any(), any()))
                .thenReturn(new SliceImpl<>(List.of()));

        feedbackService.findOtherReviews(BOOK_ID, AUTHOR_ID, sort, page);

        verify(feedbackRepository).findByBookIdAndUserIdNot(eq(BOOK_ID),
                eq(AUTHOR_ID), captor.capture());
        return captor.getValue();
    }

    private List<Sort.Order> orders(ReviewSort sort) {
        return requestedPage(sort, 0).getSort().toList();
    }
}
