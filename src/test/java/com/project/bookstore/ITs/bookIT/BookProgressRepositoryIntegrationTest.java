package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.repository.BookProgressRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link BookProgressRepository#findAllByUserIdAndBookState} against the real database.
 * <p>
 * Read-only, and uses the generic seeded user anne@example.com (id 2), whose only
 * progress row in db/init.sql is book 1 marked as read (state 3). Other tests change
 * user 1's rows, so they are not relied on here.
 */
class BookProgressRepositoryIntegrationTest extends BaseTest {

    private static final Long ANNE_ID = 2L;
    private static final Integer CURRENTLY_READING = 2;
    private static final Integer READ = 3;

    @Autowired
    private BookProgressRepository bookProgressRepository;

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
}
