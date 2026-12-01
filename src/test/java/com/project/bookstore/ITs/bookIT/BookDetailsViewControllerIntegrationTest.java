package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.model.Feedback;
import com.project.bookstore.model.FeedbackKey;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.FeedbackRepository;
import com.project.bookstore.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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
    /** The seeded first user, used as the "someone else" in the authorization tests. */
    private static final Long OTHER_USER_ID = 1L;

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

    @Autowired
    private FeedbackRepository feedbackRepository;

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
     * Regression test for the percentageRead division: a book with pages = 0 (or NULL)
     * has to render at 0%, not take the page down.
     * <p>
     * This was a real, confirmed bug. The percentage was computed as
     * {@code (int) currentPagesRead * 100L / book.getPages()} with no guard, so such a
     * book threw ArithmeticException (0 pages) or NullPointerException (NULL pages) and
     * the details page 500ed. It went unnoticed because no seeded book hits it — all
     * three have real page counts (480/636/416) — while Book.pages is a nullable
     * column, so a 0 or NULL arriving through an import or a bad admin edit was enough
     * to take the page down. BookDetailsViewController#percentageRead now guards both
     * cases and returns 0.
     * <p>
     * The three tests above cover the normal path, which this one must not change: they
     * pin 0% for a NULL pages-read row and 28% for 120 of 416 pages.
     */
    @Test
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

    // --- POST handlers: these used to depend on a currentBook field left over from a
    // --- previous GET on the same singleton bean. Every test below posts straight to the
    // --- handler with no preceding page view, which is exactly what that field made
    // --- impossible, so they only pass while the book id travels in the request.

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_addingReview_withoutVisitingThePageFirst_then_itIsSavedAgainstThatBook() throws Exception {
        final var key = new FeedbackKey(READER_ID, UNTRACKED_BOOK_ID);
        try {
            mockMvc.perform(post("/bookdetails/addreview")
                            .with(csrf())
                            .param("bookId", String.valueOf(UNTRACKED_BOOK_ID))
                            .param("rating", String.valueOf(RATING))
                            .param("comment", COMMENT))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/bookdetails/" + UNTRACKED_BOOK_ID));

            final var saved = feedbackRepository.findById(key);
            assertThat(saved).isPresent();
            assertThat(saved.get().getRating()).isEqualTo(RATING);
            assertThat(saved.get().getComment()).isEqualTo(COMMENT);
            assertThat(saved.get().getBook().getId()).isEqualTo(UNTRACKED_BOOK_ID);
            assertThat(saved.get().getUser().getId()).isEqualTo(READER_ID);
        } finally {
            feedbackRepository.deleteById(key);
        }
    }

    /**
     * The cross-wiring the old field allowed: two book pages open, the second GET
     * overwrote the field, and a review submitted from the first page was filed against
     * the second book. Posting two reviews back to back has to keep them separate.
     */
    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_reviewingTwoBooksInSequence_then_eachReviewLandsOnItsOwnBook() throws Exception {
        final var firstKey = new FeedbackKey(READER_ID, UNTRACKED_BOOK_ID);
        final var secondKey = new FeedbackKey(READER_ID, READING_BOOK_ID);
        try {
            mockMvc.perform(post("/bookdetails/addreview")
                            .with(csrf())
                            .param("bookId", String.valueOf(UNTRACKED_BOOK_ID))
                            .param("rating", "5")
                            .param("comment", "Review of the first book"))
                    .andExpect(redirectedUrl("/bookdetails/" + UNTRACKED_BOOK_ID));

            mockMvc.perform(post("/bookdetails/addreview")
                            .with(csrf())
                            .param("bookId", String.valueOf(READING_BOOK_ID))
                            .param("rating", "3")
                            .param("comment", "Review of the second book"))
                    .andExpect(redirectedUrl("/bookdetails/" + READING_BOOK_ID));

            assertThat(feedbackRepository.findById(firstKey)).isPresent();
            assertThat(feedbackRepository.findById(firstKey).get().getComment())
                    .isEqualTo("Review of the first book");
            assertThat(feedbackRepository.findById(secondKey)).isPresent();
            assertThat(feedbackRepository.findById(secondKey).get().getComment())
                    .isEqualTo("Review of the second book");
        } finally {
            feedbackRepository.deleteById(firstKey);
            feedbackRepository.deleteById(secondKey);
        }
    }

    /**
     * bookId is a required request parameter on purpose. If it ever becomes optional,
     * the handler is back to guessing which book the review belongs to — so a form that
     * forgets to send it must fail loudly rather than silently write to the wrong row.
     */
    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_addingReviewWithoutBookId_then_requestIsRejected() throws Exception {
        mockMvc.perform(post("/bookdetails/addreview")
                        .with(csrf())
                        .param("rating", String.valueOf(RATING))
                        .param("comment", COMMENT))
                .andExpect(status().isBadRequest());

        assertThat(feedbackRepository.findById(new FeedbackKey(READER_ID, UNTRACKED_BOOK_ID))).isEmpty();
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_deletingReview_then_itIsRemovedAndRedirectGoesToItsOwnBook() throws Exception {
        final var key = new FeedbackKey(READER_ID, UNTRACKED_BOOK_ID);
        final var feedback = new Feedback();
        feedback.setFeedbackKey(key);
        feedback.setUser(userRepository.findById(READER_ID).get());
        feedback.setBook(bookRepository.findById(UNTRACKED_BOOK_ID).get());
        feedback.setRating(RATING);
        feedback.setComment(COMMENT);
        feedback.setDate(LOCAL_DATE);
        feedbackRepository.save(feedback);

        try {
            mockMvc.perform(post("/bookdetails/deletereview")
                            .with(csrf())
                            .param("userId", String.valueOf(READER_ID))
                            .param("bookId", String.valueOf(UNTRACKED_BOOK_ID)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/bookdetails/" + UNTRACKED_BOOK_ID));

            assertThat(feedbackRepository.findById(key)).isEmpty();
        } finally {
            feedbackRepository.findById(key).ifPresent(feedbackRepository::delete);
        }
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_updatingPages_withoutVisitingThePageFirst_then_progressIsSavedForThatBook() throws Exception {
        final var key = new BookProgressKey(READER_ID, READING_BOOK_ID);
        try {
            mockMvc.perform(post("/bookdetails/update-pages")
                            .with(csrf())
                            .param("bookId", String.valueOf(READING_BOOK_ID))
                            .param("progressPage", String.valueOf(PROGRESS_PAGE)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/bookdetails/" + READING_BOOK_ID));

            final var saved = bookProgressRepository.findById(key);
            assertThat(saved).isPresent();
            assertThat(saved.get().getProgressPage()).isEqualTo(PROGRESS_PAGE);
        } finally {
            bookProgressRepository.deleteById(key);
        }
    }

    /**
     * The handler contract has two halves and the tests above only cover one: they post
     * bookId directly, so they pass even if no form on the page actually sends it. This
     * checks the other half — that the rendered page really carries the hidden bookId
     * input the addreview and update-pages handlers require. Without it those forms get
     * a 400 and, because the AJAX helper only reloads on an ok/redirected response,
     * the user sees the click do nothing at all.
     */
    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_renderingTheDetailsPage_then_itsFormsCarryTheBookId() throws Exception {
        final var progress = bookProgressRepository.save(BookProgress.builder()
                .bookProgressKey(new BookProgressKey(READER_ID, READING_BOOK_ID))
                .user(userRepository.findById(READER_ID).get())
                .book(bookRepository.findById(READING_BOOK_ID).get())
                .progressPage(PROGRESS_PAGE)
                .bookState(BookStateEnum.fromEnumToInt(BookStateEnum.CURRENTLY_READING))
                .build());
        try {
            final var html = mockMvc.perform(get("/bookdetails/" + READING_BOOK_ID))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            // the addreview form plus the update-pages form, which only renders while
            // the book is currently reading — hence the progress row above
            final var bookIdInputs = html.split("name=\"bookId\"", -1).length - 1;
            assertThat(bookIdInputs)
                    .as("hidden bookId inputs on the details page")
                    .isGreaterThanOrEqualTo(2);
            assertThat(html).contains(String.valueOf(READING_BOOK_ID));
        } finally {
            bookProgressRepository.deleteById(progress.getBookProgressKey());
        }
    }

    /**
     * The delete form is only rendered for the review's owner or an admin
     * (bookdetails.html, {@code th:if="${isAdmin or (loggedUserId==feedback.user.id)}"}),
     * but hiding a button is not enforcement: the posted FeedbackKey names whose review
     * to delete, so a hand-crafted POST used to delete anyone's review. The handler now
     * checks the key against the caller.
     */
    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_deletingAnotherUsersReview_then_itIsRejectedAndTheReviewSurvives() throws Exception {
        final var victimKey = seedReviewFor(OTHER_USER_ID, READING_BOOK_ID);
        try {
            mockMvc.perform(post("/bookdetails/deletereview")
                            .with(csrf())
                            .param("userId", String.valueOf(OTHER_USER_ID))
                            .param("bookId", String.valueOf(READING_BOOK_ID)))
                    .andExpect(status().isForbidden());

            assertThat(feedbackRepository.findById(victimKey)).isPresent();
        } finally {
            feedbackRepository.findById(victimKey).ifPresent(feedbackRepository::delete);
        }
    }

    @Test
    @WithMockUser(username = READER_EMAIL, authorities = "ROLE_ADMIN")
    void when_adminDeletesAnotherUsersReview_then_itIsRemoved() throws Exception {
        final var key = seedReviewFor(OTHER_USER_ID, READING_BOOK_ID);
        try {
            mockMvc.perform(post("/bookdetails/deletereview")
                            .with(csrf())
                            .param("userId", String.valueOf(OTHER_USER_ID))
                            .param("bookId", String.valueOf(READING_BOOK_ID)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/bookdetails/" + READING_BOOK_ID));

            assertThat(feedbackRepository.findById(key)).isEmpty();
        } finally {
            feedbackRepository.findById(key).ifPresent(feedbackRepository::delete);
        }
    }

    private FeedbackKey seedReviewFor(Long userId, Long bookId) {
        final var key = new FeedbackKey(userId, bookId);
        final var feedback = new Feedback();
        feedback.setFeedbackKey(key);
        feedback.setUser(userRepository.findById(userId).get());
        feedback.setBook(bookRepository.findById(bookId).get());
        feedback.setRating(RATING);
        feedback.setComment(COMMENT);
        feedback.setDate(LOCAL_DATE);
        feedbackRepository.save(feedback);
        return key;
    }
}
