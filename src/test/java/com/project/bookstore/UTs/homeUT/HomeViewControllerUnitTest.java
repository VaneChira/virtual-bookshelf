package com.project.bookstore.UTs.homeUT;

import com.project.bookstore.controller.view.HomeViewController;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.projection.ReaderCount;
import com.project.bookstore.service.BookProgressService;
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

    @Mock
    private BookService bookService;

    @Mock
    private UserService userService;

    @Mock
    private BookProgressService bookProgressService;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private HomeViewController controller;

    @Test
    void topUsers_arePassedToThePageExactlyAsTheServiceReturnsThem() {
        final var first = mock(ReaderCount.class);
        final var second = mock(ReaderCount.class);
        final var topUsers = List.of(first, second);
        when(userService.getTopUsers()).thenReturn(topUsers);
        final var model = new ExtendedModelMap();

        controller.viewInHomePage(model, null, USER_ID);

        assertThat(model.getAttribute("topUsersByBooksRead")).isSameAs(topUsers);
    }

    @Test
    void homePage_loadsEveryShelfForTheLoggedInUser_andKeepsTheSearchKeyword() {
        when(userService.getTopUsers()).thenReturn(List.of());
        final var model = new ExtendedModelMap();

        final var view = controller.viewInHomePage(model, "Origin", USER_ID);

        assertThat(view).isEqualTo("index");
        assertThat(model.getAttribute("keyword")).isEqualTo("Origin");
        verify(bookService).listAll("Origin");
        verify(bookRepository).findAllWishlistByUser(USER_ID);
        verify(bookRepository).findAllCurrentlyReadingByUser(USER_ID);
        verify(bookProgressService).percentReadOfCurrentlyReadingBooks(USER_ID);
        verify(bookService).getStatelessBooksByUserId(USER_ID);
        assertThat(model.asMap()).containsKeys("books", "wishlistBooks", "readingbooks",
                "readingProgress", "recommendationBooks", "topUsersByBooksRead");
    }

    @Test
    void homePage_rendersWithoutASearch_whenNoKeywordIsGiven() {
        when(userService.getTopUsers()).thenReturn(List.of());
        final var model = new ExtendedModelMap();

        controller.viewInHomePage(model, null, USER_ID);

        assertThat(model.getAttribute("keyword")).isNull();
        verify(bookService).listAll(null);
    }
}
