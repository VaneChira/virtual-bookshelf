package com.project.bookstore.ITs.homeIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers GET / through a real request, so GlobalModelAttributes runs first and hands the
 * controller its {@code loggedUserId}, just as in the running app.
 * <p>
 * The "Bookshelves" counts are not separate queries: Wishlist and Currently Reading are the
 * sizes of the lists the page already loads, and Read is GlobalModelAttributes'
 * {@code readBooksCount}. These tests check the numbers that actually end up in the HTML.
 * <p>
 * Logs in as the seeded second user, who has one book read (book 1) and nothing else.
 * Rows a test adds are removed again in a finally block, because the database is shared.
 * <p>
 * MockMvc's request logging is off ({@code print = NONE}): it calls toString() on every model
 * value after the request has finished, and Book.toString() reads the lazy genresInBooks
 * collection, which throws LazyInitializationException once the session is closed. The page
 * itself renders fine (the template runs while the session is still open).
 */
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
public class HomeViewControllerIntegrationTest extends BaseTest {

    private static final String READER_EMAIL = "anne@example.com";
    private static final Long READER_ID = 2L;
    /** No user_book row exists for (user 2, book 2) or (user 2, book 3) in db/init.sql. */
    private static final Long WISHLIST_BOOK_ID = 2L;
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
    void when_notLoggedIn_then_homePageRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_shelvesAreEmpty_then_countsShowZero_andPageStillRenders() throws Exception {
        final var html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("wishlistBooks", empty()))
                .andExpect(model().attribute("readingbooks", empty()))
                .andExpect(model().attribute("readBooksCount", 1))
                .andExpect(content().string(containsString("Nothing on the go yet")))
                .andReturn().getResponse().getContentAsString();

        assertShelfCount(html, "Wishlist", 0);
        assertShelfCount(html, "Currently Reading", 0);
        assertShelfCount(html, "Read", 1);
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_userHasABookOnEveryShelf_then_eachCountMatchesItsShelf() throws Exception {
        final var wishlist = saveProgress(WISHLIST_BOOK_ID, BookStateEnum.WISHLIST);
        final var reading = saveProgress(READING_BOOK_ID, BookStateEnum.CURRENTLY_READING);
        try {
            final var html = mockMvc.perform(get("/"))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("wishlistBooks",
                            contains(hasProperty("id", is(WISHLIST_BOOK_ID)))))
                    .andExpect(model().attribute("readingbooks",
                            contains(hasProperty("id", is(READING_BOOK_ID)))))
                    .andReturn().getResponse().getContentAsString();

            assertShelfCount(html, "Wishlist", 1);
            assertShelfCount(html, "Currently Reading", 1);
            assertShelfCount(html, "Read", 1);
        } finally {
            bookProgressRepository.deleteById(wishlist.getBookProgressKey());
            bookProgressRepository.deleteById(reading.getBookProgressKey());
        }
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_noKeywordIsGiven_then_keywordIsNull_andNoSearchResultsAreShown() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("keyword", nullValue()))
                .andExpect(content().string(not(containsString("<h3>Results</h3>"))));
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_searchingByKeyword_then_matchingBooksAreReturned() throws Exception {
        mockMvc.perform(get("/").param("keyword", "Origin"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("keyword", "Origin"))
                .andExpect(model().attribute("books", hasItem(hasProperty("bookTitle", is("Origin")))))
                .andExpect(content().string(containsString("<h3>Results</h3>")));
    }

    /**
     * Runs the real top-users SQL: the seeded reader is the only one with a finished book.
     */
    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_onlyOneUserHasReadABook_then_topUsersListsJustThatUser() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("topUsersByBooksRead", aMapWithSize(1)))
                .andExpect(content().string(containsString("has read: 1 book(s)")));
    }

    private BookProgress saveProgress(Long bookId, BookStateEnum state) {
        final Book book = bookRepository.findById(bookId).get();
        return bookProgressRepository.save(BookProgress.builder()
                .bookProgressKey(new BookProgressKey(READER_ID, bookId))
                .user(userRepository.findById(READER_ID).get())
                .book(book)
                .progressPage(0L)
                .bookState(BookStateEnum.fromEnumToInt(state))
                .build());
    }

    /** Finds e.g. {@code Wishlist</a> <span class="shelf-count">1</span>} in the sidebar. */
    private static void assertShelfCount(String html, String shelf, int expected) {
        final var pattern = Pattern.compile(Pattern.quote(shelf + "</a>")
                + "\\s*<span class=\"shelf-count\">" + expected + "</span>");
        assertThat(pattern.matcher(html).find())
                .as("shelf count for %s should be %d", shelf, expected)
                .isTrue();
    }
}
