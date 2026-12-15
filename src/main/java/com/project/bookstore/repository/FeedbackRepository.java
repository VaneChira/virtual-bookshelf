package com.project.bookstore.repository;

import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, FeedbackKey> {
    List<Feedback> findAllByBookId(Long bookId);
}
