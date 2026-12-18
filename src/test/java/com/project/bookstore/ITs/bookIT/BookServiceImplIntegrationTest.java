package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real-database counterpart to BookServiceImplUnitTest: exercises
 * BookService.findSuggestions() and BookService.search() against the seeded
 * Testcontainers MySQL instance, so the native queries in BookRepository actually run
 * (a mocked repository in a unit test can't catch a broken native query).
 */
public class BookServiceImplIntegrationTest extends BaseTest {

    @Autowired
    private BookService bookService;

    @Test
    void findSuggestions_returnsBooksMatchingTitle_whenKeywordMatchesABookTitle() {
        final var suggestions = bookService.findSuggestions("Origin");

        assertThat(suggestions).extracting("bookTitle").contains("Origin");
    }

    @Test
    void findSuggestions_returnsBooksMatchingAuthor_whenKeywordMatchesAnAuthorName() {
        final var suggestions = bookService.findSuggestions("Frankopan");

        assertThat(suggestions).extracting("bookTitle").contains("The Silk Roads");
    }

    @Test
    void findSuggestions_ignoresStopwords_insteadOfMatchingEveryBookThatContainsThem() {
        final var suggestions = bookService.findSuggestions("the origin");

        // "The Silk Roads" contains "the" too - without stopword filtering it would
        // show up here just as noise, unrelated to what was actually searched for.
        assertThat(suggestions).extracting("bookTitle").containsExactly("Origin");
    }

    @Test
    void search_returnsBooksMatchingTitle_whenKeywordMatchesABookTitle() {
        final var results = bookService.search("Origin").books();

        assertThat(results).extracting("bookTitle").contains("Origin");
    }

    @Test
    void search_returnsBooksMatchingAuthor_whenKeywordMatchesAnAuthorName() {
        final var results = bookService.search("Frankopan").books();

        assertThat(results).extracting("bookTitle").contains("The Silk Roads");
    }

    @Test
    void search_ignoresStopwords_insteadOfMatchingEveryBookThatContainsThem() {
        final var results = bookService.search("the origin").books();

        // "The Silk Roads" contains "the" too - without stopword filtering it would
        // show up here just as noise, unrelated to what was actually searched for.
        assertThat(results).extracting("bookTitle").containsExactly("Origin");
    }

    @Test
    void search_putsTheBookMatchingMoreWordsFirst_acrossSeparateQueries() {
        // each word is its own query returning its own Book objects: Origin is found by both
        // "dan" and "brown" and must be counted as one book matching two words
        final var results = bookService.search("silk dan brown").books();

        assertThat(results).extracting("bookTitle").containsExactly("Origin", "The Silk Roads");
    }

    @Test
    void search_showsTheBooksOfTheWordsFound_andSaysSomeWereNot_whenAWordMatchesNothing() {
        final var result = bookService.search("dan bitman");

        assertThat(result.books()).extracting("bookTitle").containsExactly("Origin");
        assertThat(result.someWordsNotFound()).isTrue();
    }

    @Test
    void findSuggestions_sortsBooksMatchingAsManyWordsByTitle() {
        final var suggestions = bookService.findSuggestions("silk origin");

        assertThat(suggestions).extracting("bookTitle").containsExactly("Origin", "The Silk Roads");
    }
}
