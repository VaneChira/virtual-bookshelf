package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers the model attributes GET /bookdetails/{id} hands to bookdetails.html: the progress dropdown label,
 * the two flags that decide whether the progress bar and the "Update progress" form render, and the
 * bookStateExists flag behind the "Reset progress" form.
 * <p>
 * All three states are driven through a real HTTP request rather than a repository
 * call, so ModelAttributesController (a global {@code @ControllerAdvice}) actually
 * runs, matching real request conditions.
 * <p>
 * Everything here logs in as the seeded second user. The seeded first user owns the
 * currently-reading row in db/init.sql, but that account carries a real personal
 * email, so these tests insert their own row for user 2 instead of reusing it.
 */
@AutoConfigureMockMvc
public class BookDetailsViewControllerIntegrationTest extends BaseTest {

    private static final String READER_EMAIL = "anne@example.com";
    private static final Long READER_ID = 2L;

    /** db/init.sql seeds (user 2, book 1) with book_state = READ and NULL pages read. */
    private static final Long READ_BOOK_ID = 1L;
    /** No user_book row exists for (user 2, book 2). */
    private static final Long UNTRACKED_BOOK_ID = 2L;
    /** Free for this test to claim: 416 pages, no seeded row for user 2. */
    private static final Long READING_BOOK_ID = 3L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookProgressRepository bookProgressRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_bookIsMarkedRead_then_progressShowsReadAndOnlyTheReadFlagIsSet() throws Exception {
        mockMvc.perform(get("/bookdetails/" + READ_BOOK_ID))
                .andExpect(status().isOk())
                .andExpect(model().attribute("progress", BookStateEnum.READ.getLabel()))
                .andExpect(model().attribute("isCurrentlyReading", false))
                .andExpect(model().attribute("isCurrentlyReadingOrRead", true))
                .andExpect(model().attribute("bookStateExists", true))
                // progress_pages is NULL on that row, which has to read as 0, not blow up
                .andExpect(model().attribute("percentageRead", 0L));
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_bookHasNoProgressRow_then_progressFallsBackToSetProgressWithNoFlags() throws Exception {
        mockMvc.perform(get("/bookdetails/" + UNTRACKED_BOOK_ID))
                .andExpect(status().isOk())
                .andExpect(model().attribute("progress", BookStateEnum.NONE.getLabel()))
                .andExpect(model().attribute("isCurrentlyReading", false))
                .andExpect(model().attribute("isCurrentlyReadingOrRead", false))
                .andExpect(model().attribute("bookStateExists", false))
                .andExpect(model().attribute("percentageRead", 0L));
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_bookIsCurrentlyReading_then_bothFlagsAreSetAndPercentageIsComputed() throws Exception {
        final var progress = bookProgressRepository.save(BookProgress.builder()
                .bookProgressKey(new BookProgressKey(READER_ID, READING_BOOK_ID))
                .user(userRepository.findById(READER_ID).get())
                .book(bookRepository.findById(READING_BOOK_ID).get())
                .progressPage(PROGRESS_PAGE)
                .bookState(BookStateEnum.fromEnumToInt(BookStateEnum.CURRENTLY_READING))
                .build());
        try {
            mockMvc.perform(get("/bookdetails/" + READING_BOOK_ID))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("progress", BookStateEnum.CURRENTLY_READING.getLabel()))
                    .andExpect(model().attribute("isCurrentlyReading", true))
                    .andExpect(model().attribute("isCurrentlyReadingOrRead", true))
                    .andExpect(model().attribute("bookStateExists", true))
                    // 120 of 416 pages
                    .andExpect(model().attribute("percentageRead", 28L));
        } finally {
            bookProgressRepository.deleteById(progress.getBookProgressKey());
        }
    }

    /**
     * KNOWN BUG, kept disabled so it does not break the build — remove the
     * {@code @Disabled} once BookDetailsViewController#bookDetails guards the division.
     * <p>
     * percentageRead is computed as {@code (int) currentPagesRead * 100L / book.getPages()}
     * with no guard, so a book with pages = 0 throws ArithmeticException and a book with
     * NULL pages throws NullPointerException — the details page 500s instead of
     * rendering. No seeded book hits it (480/636/416 pages), which is why it has gone
     * unnoticed; Book.pages is a nullable column, so a 0 or NULL slipping in through an
     * import or a bad admin edit is enough to take the page down.
     * <p>
     * The fix is a guard returning 0 when pages is null or <= 0.
     */
    @Test
    @Disabled("Known bug: percentageRead divides by book.getPages() with no zero/null guard")
    @WithMockUser(username = READER_EMAIL)
    void when_bookHasZeroPages_then_detailsPageStillRenders() throws Exception {
        final var pagelessBook = new Book();
        pagelessBook.setBookTitle("Book With No Pages");
        pagelessBook.setDescription("Edge case: a book whose page count is zero.");
        pagelessBook.setPages(0L);
        pagelessBook.setYear(2020);
        pagelessBook.setLanguage("English");
        final var saved = bookRepository.save(pagelessBook);
        try {
            mockMvc.perform(get("/bookdetails/" + saved.getId()))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("percentageRead", 0L));
        } finally {
            bookRepository.deleteById(saved.getId());
        }
    }
}
