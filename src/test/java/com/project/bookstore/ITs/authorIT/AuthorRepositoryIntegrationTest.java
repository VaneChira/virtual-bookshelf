package com.project.bookstore.ITs.authorIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Author;
import com.project.bookstore.repository.AuthorRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link AuthorRepository#findTop8ByNameContainingIgnoreCaseOrderByNameAsc}, the query behind the
 * author suggestions on the admin book form, against the real database.
 * Seeded authors: Dan Brown, Peter Frankopan, Stephen Fry. Authors added here are removed after each test.
 */
class AuthorRepositoryIntegrationTest extends BaseTest {

    private static final String TEST_PREFIX = "Suggestion Test ";

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void removeTestAuthors() {
        jdbcTemplate.update("DELETE FROM author WHERE name LIKE ?", TEST_PREFIX + "%");
    }

    @Test
    void findTop8ByName_matchesTextAnywhereInTheName_inAlphabeticalOrder() {
        // "an" is in the middle of both "Dan Brown" and "Peter Frankopan"
        assertThat(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc("an"))
                .extracting(Author::getName)
                .containsSubsequence("Dan Brown", "Peter Frankopan")
                .doesNotContain("Stephen Fry");
    }

    @Test
    void findTop8ByName_ignoresCase() {
        assertThat(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc("sTePhEn"))
                .extracting(Author::getName)
                .containsExactly("Stephen Fry");
    }

    @Test
    void findTop8ByName_returnsAtMostEightAuthors() {
        for (int i = 1; i <= 10; i++) {
            final var author = new Author();
            author.setName(TEST_PREFIX + String.format("%02d", i));
            authorRepository.save(author);
        }

        assertThat(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc(TEST_PREFIX))
                .extracting(Author::getName)
                .containsExactly(TEST_PREFIX + "01", TEST_PREFIX + "02", TEST_PREFIX + "03", TEST_PREFIX + "04",
                        TEST_PREFIX + "05", TEST_PREFIX + "06", TEST_PREFIX + "07", TEST_PREFIX + "08");
    }

    @Test
    void findTop8ByName_treatsPercentAndUnderscoreAsPlainCharacters() {
        // unescaped, "%" would match every author
        assertThat(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc("%")).isEmpty();
        assertThat(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc("_")).isEmpty();
    }
}
