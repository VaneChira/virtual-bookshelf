package com.project.bookstore.service;

import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.model.User;

import java.util.List;
import java.util.Optional;

public interface FeedbackService {
    List<Feedback> getFeedbacksByBook(Long bookId);

    /** The review this user left on this book, if they left one. */
    Optional<Feedback> findReview(Long userId, Long bookId);

    /**
     * Average of the ratings given in these reviews. Reviews without a rating are left out,
     * and it is null when nothing is rated (the page then shows "No ratings yet").
     */
    Double averageRating(List<Feedback> feedbacks);

    /** Saves the user's review of the book, dated today. */
    Feedback addReview(User user, Long bookId, Feedback feedback);

    /**
     * Deletes the review the key names. Only its author or an admin may delete it: the key comes
     * from the request, so it is checked against the caller rather than trusted.
     */
    void deleteReview(FeedbackKey feedbackKey, Long callerId, boolean callerIsAdmin);
}
