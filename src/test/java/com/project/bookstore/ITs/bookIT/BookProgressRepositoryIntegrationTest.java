package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * BookProgressRepository's queries against the real database.
 * <p>
 * The findAllByUserIdAndBookState tests are read-only and use the generic seeded user
 * anne@example.com (id 2), whose only progress row in db/init.sql is book 1 marked as read
 * (state 3). Other tests change user 1's rows, so they are not relied on here.
 * <p>
 * The ranking tests (findTopReaders, findMostReadGenres) need several readers, so they insert
 * throwaway users with ids from {@link #FIRST_TEST_USER_ID} up, and {@link #removeTestRows()}
 * deletes them again. The database is shared with other tests, which may have readers of their
 * own, so the top-readers tests only look at the throwaway users' positions in the result.
 * <p>
 * Seeded books and their single genre: 1 Origin (Fiction), 2 The Silk Roads (History),
 * 3 Mythos (Fantasy).
 */
class BookProgressRepositoryIntegrationTest extends BaseTest {

    private static final Long ANNE_ID = 2L;
    private static final Integer WISHLIST = 1;
    private static final Integer CURRENTLY_READING = 2;
    private static final Integer READ = 3;

    private static final long FIRST_TEST_USER_ID = 9001;
    private static final long ORIGIN = 1;
    private static final long SILK_ROADS = 2;
    private static final long MYTHOS = 3;
    private static final long FICTION_GENRE = 2;

    @Autowired
    private BookProgressRepository bookProgressRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** JUnit creates a new instance per test, so every test starts again at FIRST_TEST_USER_ID. */
    private long nextTestUserId = FIRST_TEST_USER_ID;

    @AfterEach
    void removeTestRows() {
        jdbcTemplate.update("DELETE FROM genres_in_books WHERE genre_id = ? AND book_id = ?",
                FICTION_GENRE, SILK_ROADS);
        jdbcTemplate.update("DELETE FROM user_book WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user WHERE id >= ?", FIRST_TEST_USER_ID);
    }

    @Test
    void findAllByUserIdAndBookState_returnsOnlyThatUsersRowsInThatState() {
        final var readRows = bookProgressRepository.findAllByUserIdAndBookState(ANNE_ID, READ);

        assertThat(readRows)
                .extracting(BookProgress::getBook)
                .extracting(book -> book.getId())
                .containsExactly(1L);
        assertThat(readRows).allSatisfy(row -> {
            assertThat(row.getUser().getId()).isEqualTo(ANNE_ID);
            assertThat(row.getBookState()).isEqualTo(READ);
        });
    }

    @Test
    void findAllByUserIdAndBookState_isEmpty_whenTheUserHasNoRowsInThatState() {
        assertThat(bookProgressRepository.findAllByUserIdAndBookState(ANNE_ID, CURRENTLY_READING)).isEmpty();
    }

    // --- findTopReaders ---

    /**
     * Most books read first; readers tied on the count come out by name, so the order never
     * changes between page loads. Only rows in the asked state count.
     */
    @Test
    void findTopReaders_ranksByBooksRead_thenByName_countingOnlyTheGivenState() {
        final var alpha = createUser("Test Alpha");
        final var charlie = createUser("Test Charlie");
        final var bravo = createUser("Test Bravo");
        final var onlyReading = createUser("Test Reading");
        addBook(alpha, ORIGIN, READ);
        addBook(alpha, SILK_ROADS, READ);
        addBook(alpha, MYTHOS, READ);
        addBook(charlie, ORIGIN, READ);
        addBook(charlie, MYTHOS, READ);
        addBook(bravo, SILK_ROADS, READ);
        addBook(bravo, MYTHOS, READ);
        addBook(bravo, ORIGIN, WISHLIST);
        addBook(onlyReading, ORIGIN, CURRENTLY_READING);
        addBook(onlyReading, SILK_ROADS, CURRENTLY_READING);
        addBook(onlyReading, MYTHOS, CURRENTLY_READING);

        final var testReaders = testRowsOnly(bookProgressRepository.findTopReaders(READ, 100));

        assertThat(testReaders)
                .extracting(ReaderCount::getId, ReaderCount::getName, ReaderCount::getBooksRead)
                .containsExactly(
                        tuple(alpha, "Test Alpha", 3L),
                        tuple(bravo, "Test Bravo", 2L),
                        tuple(charlie, "Test Charlie", 2L));
    }

    @Test
    void findTopReaders_returnsNoMoreRowsThanTheLimit() {
        final var first = createUser("Test First");
        final var second = createUser("Test Second");
        addBook(first, ORIGIN, READ);
        addBook(second, ORIGIN, READ);

        // anne (seeded) plus the two above: at least 3 readers exist
        assertThat(bookProgressRepository.findTopReaders(READ, 2)).hasSize(2);
    }

    // --- findMostReadGenres ---

    @Test
    void findMostReadGenres_ranksTheUsersGenresByBooksRead_countingOnlyTheGivenState() {
        // The Silk Roads gets a second genre, Fiction, for this test only,
        // so Fiction ends up with 2 read books (Origin and The Silk Roads)
        jdbcTemplate.update("INSERT INTO genres_in_books (genre_id, book_id) VALUES (?, ?)",
                FICTION_GENRE, SILK_ROADS);
        final var reader = createUser("Test Genres");
        addBook(reader, ORIGIN, READ);
        addBook(reader, SILK_ROADS, READ);
        addBook(reader, MYTHOS, CURRENTLY_READING);

        final var genres = bookProgressRepository.findMostReadGenres(reader, READ, 5);

        // Fantasy (Mythos) is only being read, so it is not counted
        assertThat(genres)
                .extracting(GenreCount::getType, GenreCount::getBooksRead)
                .containsExactly(tuple("Fiction", 2L), tuple("History", 1L));
    }

    @Test
    void findMostReadGenres_ordersTiedGenresByName_andRespectsTheLimit() {
        final var reader = createUser("Test Ties");
        addBook(reader, ORIGIN, READ);
        addBook(reader, SILK_ROADS, READ);
        addBook(reader, MYTHOS, READ);

        assertThat(bookProgressRepository.findMostReadGenres(reader, READ, 5))
                .extracting(GenreCount::getType)
                .containsExactly("Fantasy", "Fiction", "History");
        assertThat(bookProgressRepository.findMostReadGenres(reader, READ, 2))
                .extracting(GenreCount::getType)
                .containsExactly("Fantasy", "Fiction");
    }

    @Test
    void findMostReadGenres_isEmpty_whenTheUserHasNotFinishedABook() {
        final var reader = createUser("Test Nothing Read");
        addBook(reader, ORIGIN, CURRENTLY_READING);

        assertThat(bookProgressRepository.findMostReadGenres(reader, READ, 5)).isEmpty();
    }

    private long createUser(String name) {
        final var id = nextTestUserId++;
        jdbcTemplate.update("INSERT INTO user (id, name, email) VALUES (?, ?, ?)",
                id, name, "user" + id + "@example.test");
        return id;
    }

    private void addBook(long userId, long bookId, int state) {
        jdbcTemplate.update("INSERT INTO user_book (user_id, book_id, progress_pages, book_state) "
                + "VALUES (?, ?, 0, ?)", userId, bookId, state);
    }

    private static List<ReaderCount> testRowsOnly(List<ReaderCount> readers) {
        return readers.stream().filter(r -> r.getId() >= FIRST_TEST_USER_ID).toList();
    }
}
