package com.project.bookstore.repository;

import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, FeedbackKey> {
    List<Feedback> findAllByBookId(Long bookId);

    /**
     * One page of the book's reviews, leaving out the review of {@code userId} (the book page
     * shows the viewer's own review pinned above the list). The order comes with the page request.
     */
    Slice<Feedback> findByBookIdAndUserIdNot(Long bookId, Long userId, Pageable pageable);

    /** How many reviews the book has, rated or not. */
    long countByBookId(Long bookId);

    /** The average of the book's ratings; reviews without one are left out, and it is null when none is rated. */
    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.book.id = :bookId")
    Double findAverageRatingByBookId(Long bookId);
}
