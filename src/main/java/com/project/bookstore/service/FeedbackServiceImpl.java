package com.project.bookstore.service;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.model.ReviewSort;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.FeedbackRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static java.lang.Math.max;
import static org.springframework.data.domain.Sort.Order.asc;
import static org.springframework.data.domain.Sort.Order.desc;

@Slf4j
@Service
public class FeedbackServiceImpl implements FeedbackService {
    /** How many reviews the book page shows at a time. */
    private static final int REVIEWS_PAGE_SIZE = 5;

    private final FeedbackRepository feedbackRepository;
    private final BookService bookService;

    public FeedbackServiceImpl(FeedbackRepository feedbackRepo, BookService bookService) {
        this.feedbackRepository = feedbackRepo;
        this.bookService = bookService;
    }

    @Override
    public List<Feedback> getFeedbacksByBook(Long bookId) {
        return feedbackRepository.findAllByBookId(bookId);
    }

    @Override
    public Slice<Feedback> findOtherReviews(Long bookId, Long viewerId, ReviewSort sort, int page) {
        final var pageable = PageRequest.of(max(0, page), REVIEWS_PAGE_SIZE, toSort(sort));
        return feedbackRepository.findByBookIdAndUserIdNot(bookId, viewerId, pageable);
    }

    @Override
    public long countReviews(Long bookId) {
        return feedbackRepository.countByBookId(bookId);
    }

    @Override
    public Double averageRating(Long bookId) {
        return feedbackRepository.findAverageRatingByBookId(bookId);
    }

    /**
     * Reviews only carry the day they were written, so every order ends with the reviewer's id:
     * reviews from the same day, or with the same rating, then keep the same order on every page.
     * Unrated reviews come last whether the ratings run high to low or low to high.
     */
    private static Sort toSort(ReviewSort sort) {
        final var byReviewer = asc("feedbackKey.userId");
        return switch (sort == null ? ReviewSort.NEWEST : sort) {
            case NEWEST -> Sort.by(desc("date"), byReviewer);
            case OLDEST -> Sort.by(asc("date"), byReviewer);
            case HIGHEST -> Sort.by(desc("rating").nullsLast(), desc("date"), byReviewer);
            case LOWEST -> Sort.by(asc("rating").nullsLast(), desc("date"), byReviewer);
        };
    }

    @Override
    public Optional<Feedback> findReview(Long userId, Long bookId) {
        return feedbackRepository.findById(new FeedbackKey(userId, bookId));
    }

    @Override
    public Double averageRating(List<Feedback> feedbacks) {
        final var average = feedbacks.stream()
                .map(Feedback::getRating)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average();
        return average.isPresent() ? average.getAsDouble() : null;
    }

    @Override
    public Feedback addReview(User user, Long bookId, Feedback feedback) {
        feedback.setFeedbackKey(new FeedbackKey(user.getId(), bookId));
        feedback.setBook(bookService.findBookById(bookId));
        feedback.setDate(LocalDate.now());
        feedback.setUser(user);
        return feedbackRepository.save(feedback);
    }

    @Override
    public void deleteReview(FeedbackKey feedbackKey, Long callerId, boolean callerIsAdmin) {
        final var bookId = feedbackKey.getBookId();
        final var author = feedbackKey.getUserId();
        if (author == null || bookId == null) {
            throw new InvalidInputException("The review to delete was not specified.");
        }
        if (!callerIsAdmin && !author.equals(callerId)) {
            log.warn("User {} tried to delete the review of user {} on book {}", callerId, author, bookId);
            throw new AccessDeniedException("Cannot delete a review belonging to another user");
        }
        final var feedback = feedbackRepository.findById(feedbackKey)
                .orElseThrow(() -> new ResourceNotFoundException("That review was not found."));
        feedbackRepository.delete(feedback);
        log.info("Review of user {} on book {} deleted by user {}", author, bookId, callerId);
    }
}
