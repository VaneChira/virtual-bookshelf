package com.project.bookstore.repository;

import com.project.bookstore.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public interface BookRepository extends JpaRepository<Book, Long> {
    @Query(value = "SELECT DISTINCT b.* FROM book b " +
            "LEFT JOIN books_author ba ON b.id = ba.book_id " +
            "LEFT JOIN author a ON ba.author_id = a.id " +
            "WHERE b.book_title LIKE %:keyword% OR a.name LIKE %:keyword%", nativeQuery = true)
    Set<Book> search(String keyword);

    @Query(value = "SELECT DISTINCT b.* FROM book b " +
            "LEFT JOIN books_author ba ON b.id = ba.book_id " +
            "LEFT JOIN author a ON ba.author_id = a.id " +
            "WHERE b.book_title LIKE %:keyword% OR a.name LIKE %:keyword% LIMIT 5", nativeQuery = true)
    Set<Book> findSuggestions(String keyword);

    @Query(value = "SELECT b.* FROM book b\n" +
            "INNER JOIN genres_in_books gib\n" +
            "ON b.id = gib.book_id\n" +
            "INNER JOIN genres g\n" +
            "ON gib.genre_id=g.id\n" +
            "WHERE g.type=:genre AND b.id!=:bookId LIMIT 5", nativeQuery = true)
    List<Book> relatedBooksBasedOnGender(Long bookId, String genre);

    @Query(value = "SELECT b.* FROM book b\n" +
            "INNER JOIN user_book ub ON b.id=ub.book_id " +
            "WHERE ub.book_state=1 AND ub.user_id=:userId", nativeQuery = true)
    List<Book> findAllWishlistByUser(Long userId);

    @Query(value = "SELECT b.* FROM book b\n" +
            "INNER JOIN user_book ub ON b.id=ub.book_id " +
            "WHERE ub.book_state=2 AND ub.user_id=:userId", nativeQuery = true)
    List<Book> findAllCurrentlyReadingByUser(Long userId);

    @Query(value = "SELECT b.* FROM book b\n" +
            "INNER JOIN user_book ub ON b.id=ub.book_id " +
            "WHERE ub.book_state=3 AND ub.user_id=:userId", nativeQuery = true)
    List<Book> findAllReadByUser(Long userId);

    @Query(value = "SELECT b.* FROM book b\n" +
            "INNER JOIN user_book ub ON b.id=ub.book_id " +
            "WHERE (ub.book_state=2 OR ub.book_state=3) AND ub.user_id=:userId", nativeQuery = true)
    List<Book> findAllCurrentlyReadingAndReadByUser(Long userId);

    // books the user does not have on shelf, the "stateless ones"
    @Query(value = "SELECT b.* FROM book b "
            + "WHERE NOT EXISTS ("
            + "    SELECT 1 FROM user_book ub "
            + "    WHERE ub.book_id = b.id AND ub.user_id = :userId AND ub.book_state IN (:trackedStates)) "
            + "ORDER BY RAND() "
            + "LIMIT :limit", nativeQuery = true)
    List<Book> findUntrackedByUser(Long userId, List<Integer> trackedStates, int limit);

}
