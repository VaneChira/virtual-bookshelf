package com.project.bookstore.repository;

import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookProgressRepository extends JpaRepository<BookProgress, BookProgressKey> {

    List<BookProgress> findAllByUserEmail(String email);

    /**
     * The user's progress rows in one state, e.g. every book they are currently reading.
     * {@code bookState} is the state's number in the database (see BookStateEnum's codes).
     */
    List<BookProgress> findAllByUserIdAndBookState(Long userId, Integer bookState);

    @Query(value = "SELECT COUNT(*) FROM user_book f WHERE book_state=3 AND user_id=:userId", nativeQuery = true)
    Integer getNumberOfReadBooks(Long userId);

    @Query(value = "SELECT u.id AS id, u.name AS name, COUNT(*) AS booksRead "
            + "FROM user u JOIN user_book ub ON ub.user_id = u.id "
            + "WHERE ub.book_state = :state "
            + "GROUP BY u.id, u.name "
            + "ORDER BY booksRead DESC, u.name "
            + "LIMIT :limit", nativeQuery = true)
    List<ReaderCount> findTopReaders(int state, int limit);

    @Query(value = "SELECT g.type AS type, COUNT(*) AS booksRead "
            + "FROM genres g JOIN genres_in_books gib ON g.id = gib.genre_id "
            + "JOIN user_book ub ON ub.book_id = gib.book_id "
            + "WHERE ub.user_id = :userId AND ub.book_state = :state "
            + "GROUP BY g.type "
            + "ORDER BY booksRead DESC, g.type "
            + "LIMIT :limit", nativeQuery = true)
    List<GenreCount> findMostReadGenres(Long userId, int state, int limit);

}
