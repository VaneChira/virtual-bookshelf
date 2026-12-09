package com.project.bookstore.service;

import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.FeedbackRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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
            throw new ResourceNotFoundException("Book id not set", Book.class.getSimpleName());
        }
        if (!callerIsAdmin && !author.equals(callerId)) {
            throw new AccessDeniedException("Cannot delete a review belonging to another user");
        }
        final var feedback = feedbackRepository.findById(feedbackKey)
                .orElseThrow(() -> new ResourceNotFoundException("Error in getting the feedback", Feedback.class.getSimpleName()));
        feedbackRepository.delete(feedback);
    }
}
