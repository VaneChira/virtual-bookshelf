package com.project.bookstore.service;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.FeedbackRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class FeedbackServiceImpl implements FeedbackService {
    private final FeedbackRepository feedbackRepository;
    private final BookService bookService;

    public FeedbackServiceImpl(FeedbackRepository feedbackRepo, BookService bookService) {
        this.feedbackRepository = feedbackRepo;
        this.bookService = bookService;
    }

    @Override
    public List<Feedback> getFeedbacksByBook(Long bookId) {
        return feedbackRepository.getFeedbacksByBook(bookId);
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
