package com.project.bookstore.repository;

import com.project.bookstore.model.ReviewReply;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ReviewReplyRepository extends JpaRepository<ReviewReply, Long> {

    /**
     * The replies to the reviews these readers wrote about this book, oldest first, so a
     * conversation reads top to bottom. One query for all the reviews shown on a page.
     */
    @Query("""
            SELECT r FROM ReviewReply r
            WHERE r.review.book.id = :bookId AND r.review.user.id IN :reviewerIds
            ORDER BY r.createdAt, r.id
            """)
    List<ReviewReply> findRepliesTo(Long bookId, Collection<Long> reviewerIds);
}
