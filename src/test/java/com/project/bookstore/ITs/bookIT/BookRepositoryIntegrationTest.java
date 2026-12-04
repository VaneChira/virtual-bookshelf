package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Book;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.GenreRepository;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link BookRepository} against the real database: the book-genre mapping and the
 * recommendations query. Every test removes what it adds, so they stay
 * order-independent against the shared container.
 */
public class BookRepositoryIntegrationTest extends BaseTest {
    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    /** Saving a book with a genre writes the genres_in_books row, so the genre sees the book too. */
    @Test
    void save_bookWithAGenre_isListedUnderThatGenre() {
        final var book = new Book();
        book.setBookTitle("Test Book");
        book.setDescription("A test description.");
        book.setPages(200L);
        book.setYear(2020);
        book.setLanguage("English");
        book.setGenresInBooks(new HashSet<>(Set.of(genreRepository.findById(HISTORY_GENRE_ID).orElseThrow())));
        final var savedBook = bookRepository.save(book);

        try {
            final var history = genreRepository.findById(HISTORY_GENRE_ID).orElseThrow();
            Hibernate.initialize(history.getBooksForGenre());

            assertThat(history.getBooksForGenre()).extracting(Book::getId).contains(savedBook.getId());
        } finally {
            bookRepository.deleteById(savedBook.getId());
        }
    }

    // --- findUntrackedByUser: the home page's recommendations, i.e. books not on any of the
    // --- user's shelves. Uses throwaway users (ids from FIRST_TEST_USER_ID up), removed after
    // --- each test. Seeded books: 1 Origin, 2 The Silk Roads, 3 Mythos. Other tests may add
    // --- books of their own, so these check which seeded books are in or out, not the full list.

    private static final long FIRST_TEST_USER_ID = 9101;
    private static final List<Integer> TRACKED_STATES = List.of(1, 2, 3);
    private static final long ORIGIN = 1;
    private static final long SILK_ROADS = 2;
    private static final long MYTHOS = 3;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** JUnit creates a new instance per test, so every test starts again at FIRST_TEST_USER_ID. */
    private long nextTestUserId = FIRST_TEST_USER_ID;

    @AfterEach
    void removeTestRows() {
        jdbcTemplate.update("DELETE FROM user_book WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user WHERE id >= ?", FIRST_TEST_USER_ID);
    }

    @Test
    void findUntrackedByUser_leavesOutBooksOnTheWishlistReadingAndReadShelves() {
        final var reader = createUser();
        addBook(reader, ORIGIN, 1);
        addBook(reader, SILK_ROADS, 2);

        assertThat(untrackedIds(reader)).doesNotContain(ORIGIN, SILK_ROADS).contains(MYTHOS);

        addBook(reader, MYTHOS, 3);
        assertThat(untrackedIds(reader)).doesNotContain(ORIGIN, SILK_ROADS, MYTHOS);
    }

    /**
     * "Reset progress" keeps the user_book row but sets book_state to NULL, so the book is off
     * every shelf and must be recommended again. Same for state 0 (NONE).
     */
    @Test
    void findUntrackedByUser_includesBooksWhoseProgressWasReset() {
        final var reader = createUser();
        addBook(reader, ORIGIN, 3);
        addBook(reader, SILK_ROADS, null);
        addBook(reader, MYTHOS, 0);

        assertThat(untrackedIds(reader)).doesNotContain(ORIGIN).contains(SILK_ROADS, MYTHOS);
    }

    @Test
    void findUntrackedByUser_ignoresOtherUsersShelves() {
        final var reader = createUser();
        final var otherReader = createUser();
        addBook(otherReader, ORIGIN, 1);
        addBook(otherReader, SILK_ROADS, 2);
        addBook(otherReader, MYTHOS, 3);

        assertThat(untrackedIds(reader)).contains(ORIGIN, SILK_ROADS, MYTHOS);
    }

    @Test
    void findUntrackedByUser_returnsNoMoreBooksThanTheLimit() {
        final var reader = createUser();

        assertThat(bookRepository.findUntrackedByUser(reader, TRACKED_STATES, 2)).hasSize(2);
    }

    private List<Long> untrackedIds(long userId) {
        return bookRepository.findUntrackedByUser(userId, TRACKED_STATES, 1000).stream()
                .map(Book::getId)
                .toList();
    }

    private long createUser() {
        final var id = nextTestUserId++;
        jdbcTemplate.update("INSERT INTO user (id, name, email) VALUES (?, ?, ?)",
                id, "Test Reader " + id, "reader" + id + "@example.test");
        return id;
    }

    private void addBook(long userId, long bookId, Integer state) {
        jdbcTemplate.update("INSERT INTO user_book (user_id, book_id, progress_pages, book_state) "
                + "VALUES (?, ?, NULL, ?)", userId, bookId, state);
    }
}
