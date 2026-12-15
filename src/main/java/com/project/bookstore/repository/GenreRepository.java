package com.project.bookstore.repository;

import com.project.bookstore.model.Genre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.Set;

public interface GenreRepository extends JpaRepository<Genre, Long> {
    // genres_in_books.book_id is a foreign key to book (deleted with it), so no join to book is needed
    @Query(value = """
            SELECT DISTINCT g.* FROM genres g
            INNER JOIN genres_in_books gib ON g.id = gib.genre_id
            """, nativeQuery = true)
    Set<Genre> getAllUsedGenres();

    Optional<Genre> findByType(String type);
}
