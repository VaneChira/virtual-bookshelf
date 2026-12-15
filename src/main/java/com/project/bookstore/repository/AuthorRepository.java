package com.project.bookstore.repository;

import com.project.bookstore.model.Author;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuthorRepository extends JpaRepository<Author, Long> {
    Optional<Author> findByName(String name);

    // Author suggestions on the admin book form: names containing the typed text, any case, A-Z, at most 8.
    // Spring Data escapes % and _ in the argument, so they are matched as plain characters.
    List<Author> findTop8ByNameContainingIgnoreCaseOrderByNameAsc(String name);
}
