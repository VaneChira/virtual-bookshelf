package com.project.bookstore.ITs;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Author;
import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The unique indexes on author.name and genres.type: the database itself keeps one row per name,
 * ignoring case (the utf8mb4 collation compares case-insensitively), so a duplicate can't slip in
 * even outside the admin form. A duplicate would make findByName/findByType fail with "more than one result".
 */
class NameUniquenessIntegrationTest extends BaseTest {

    private static final String TEST_NAME = "Uniqueness Test Name";

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void removeTestRows() {
        jdbcTemplate.update("DELETE FROM author WHERE name = ?", TEST_NAME);
        jdbcTemplate.update("DELETE FROM genres WHERE type = ?", TEST_NAME);
    }

    @Test
    void aSecondAuthorWithTheSameName_isRejected_evenInADifferentCase() {
        authorRepository.saveAndFlush(author(TEST_NAME));

        assertThatThrownBy(() -> authorRepository.saveAndFlush(author(TEST_NAME.toUpperCase())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aSecondGenreWithTheSameType_isRejected_evenInADifferentCase() {
        genreRepository.saveAndFlush(genre(TEST_NAME));

        assertThatThrownBy(() -> genreRepository.saveAndFlush(genre(TEST_NAME.toLowerCase())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findByName_findsTheAuthor_inAnyCase() {
        authorRepository.saveAndFlush(author(TEST_NAME));

        assertThat(authorRepository.findByName(TEST_NAME.toLowerCase())).isNotNull();
    }

    private static Author author(String name) {
        final var author = new Author();
        author.setName(name);
        return author;
    }

    private static Genre genre(String type) {
        final var genre = new Genre();
        genre.setType(type);
        return genre;
    }
}
