package com.project.bookstore.UTs.homeUT;

import com.project.bookstore.controller.view.HomeViewController;
import com.project.bookstore.model.Book;
import com.project.bookstore.repository.projection.ReaderCount;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookSearchResult;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link HomeViewController#viewInHomePage}: which data the home page loads
 * for the logged-in user.
 * <p>
 * Ranking and limiting the "Top Users" box happens in the database now (see
 * BookProgressRepositoryIntegrationTest and UserServiceImplUnitTest); the controller only
 * passes the list through, and must not reorder or trim it.
 */
@ExtendWith(MockitoExtension.class)
class HomeViewControllerUnitTest {

    private static final Long USER_ID = 42L;
    private static final BookSearchResult NO_SEARCH = new BookSearchResult(List.of(), false);

    @Mock
    private BookService bookService;

    @Mock
    private UserService userService;

    @Mock
    private BookProgressService bookProgressService;

    @InjectMocks
    private HomeViewController controller;

    @Test
    void topUsers_arePassedToThePageExactlyAsTheServiceReturnsThem() {
        final var first = mock(ReaderCount.class);
        final var second = mock(ReaderCount.class);
        final var topUsers = List.of(first, second);
        when(userService.getTopUsers()).thenReturn(topUsers);
        when(bookService.search(any())).thenReturn(NO_SEARCH);
        final var model = new ExtendedModelMap();

        controller.viewInHomePage(model, null, USER_ID);

        assertThat(model.getAttribute("topUsersByBooksRead")).isSameAs(topUsers);
    }

    @Test
    void homePage_loadsEveryShelfForTheLoggedInUser_andKeepsTheSearchKeyword() {
        when(userService.getTopUsers()).thenReturn(List.of());
        when(bookService.search(any())).thenReturn(NO_SEARCH);
        final var model = new ExtendedModelMap();

        final var view = controller.viewInHomePage(model, "Origin", USER_ID);

        assertThat(view).isEqualTo("index");
        assertThat(model.getAttribute("keyword")).isEqualTo("Origin");
        verify(bookService).search("Origin");
        verify(bookService).findWishlistByUser(USER_ID);
        verify(bookService).findCurrentlyReadingByUser(USER_ID);
        verify(bookProgressService).percentReadOfCurrentlyReadingBooks(USER_ID);
        verify(bookService).getStatelessBooksByUserId(USER_ID);
        assertThat(model.asMap()).containsKeys("books", "wishlistBooks", "readingbooks",
                "readingProgress", "recommendationBooks", "topUsersByBooksRead");
    }

    @Test
    void homePage_passesTheSearchResultsBooks_andWhetherSomeWordsWereNotFound() {
        final var books = List.of(new Book());
        when(userService.getTopUsers()).thenReturn(List.of());
        when(bookService.search("dan bitman")).thenReturn(new BookSearchResult(books, true));
        final var model = new ExtendedModelMap();

        controller.viewInHomePage(model, "dan bitman", USER_ID);

        assertThat(model.getAttribute("books")).isSameAs(books);
        assertThat(model.getAttribute("someWordsNotFound")).isEqualTo(true);
    }

    @Test
    void homePage_rendersWithoutASearch_whenNoKeywordIsGiven() {
        when(userService.getTopUsers()).thenReturn(List.of());
        when(bookService.search(any())).thenReturn(NO_SEARCH);
        final var model = new ExtendedModelMap();

        controller.viewInHomePage(model, null, USER_ID);

        assertThat(model.getAttribute("keyword")).isNull();
        verify(bookService).search(null);
    }
}
