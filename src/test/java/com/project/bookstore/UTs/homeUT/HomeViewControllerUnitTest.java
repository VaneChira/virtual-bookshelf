package com.project.bookstore.UTs.homeUT;

import com.project.bookstore.controller.view.HomeViewController;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link HomeViewController#viewInHomePage}: mainly the "Top Users" box,
 * which must show at most 3 readers, the one with the most books read first.
 * <p>
 * {@link UserService#getTopUsers()} returns a HashMap, so it carries no order of its own: the
 * controller has to do the sorting. The maps below are built in a deliberately scrambled order
 * so the tests cannot pass by accident.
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
    void topUsers_keepsOnlyTheThreeBiggestReaders_mostBooksFirst() {
        final var topUsers = new HashMap<User, Integer>();
        topUsers.put(user(1L, "Two"), 2);
        topUsers.put(user(2L, "Nine"), 9);
        topUsers.put(user(3L, "One"), 1);
        topUsers.put(user(4L, "Five"), 5);
        topUsers.put(user(5L, "Seven"), 7);
        when(userService.getTopUsers()).thenReturn(topUsers);

        final var shown = renderTopUsers();

        assertThat(shown.keySet()).extracting(User::getName).containsExactly("Nine", "Seven", "Five");
        assertThat(shown.values()).containsExactly(9, 7, 5);
    }

    @Test
    void topUsers_showsEveryone_whenThereAreFewerThanThreeReaders() {
        final var topUsers = new HashMap<User, Integer>();
        topUsers.put(user(1L, "Few"), 1);
        topUsers.put(user(2L, "Many"), 4);
        when(userService.getTopUsers()).thenReturn(topUsers);

        final var shown = renderTopUsers();

        assertThat(shown.keySet()).extracting(User::getName).containsExactly("Many", "Few");
    }

    @Test
    void topUsers_isEmpty_whenNobodyHasFinishedABook() {
        when(userService.getTopUsers()).thenReturn(new HashMap<>());

        assertThat(renderTopUsers()).isEmpty();
    }

    /**
     * Readers tied on the same count must still be cut at 3: a tie at the boundary may not
     * let a 4th reader in. Which of the tied readers gets the last place is not defined.
     */
    @Test
    void topUsers_staysAtThree_whenReadersAreTiedAtTheCutOff() {
        final var topUsers = new HashMap<User, Integer>();
        topUsers.put(user(1L, "Leader"), 8);
        topUsers.put(user(2L, "TiedA"), 3);
        topUsers.put(user(3L, "TiedB"), 3);
        topUsers.put(user(4L, "TiedC"), 3);
        when(userService.getTopUsers()).thenReturn(topUsers);

        final var shown = renderTopUsers();

        assertThat(shown).hasSize(3);
        assertThat(shown.keySet().iterator().next().getName()).isEqualTo("Leader");
        assertThat(shown.values()).containsExactly(8, 3, 3);
    }

    @Test
    void homePage_loadsEveryShelfForTheLoggedInUser_andKeepsTheSearchKeyword() {
        when(userService.getTopUsers()).thenReturn(new HashMap<>());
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
        when(userService.getTopUsers()).thenReturn(new HashMap<>());
        final var model = new ExtendedModelMap();

        controller.viewInHomePage(model, null, USER_ID);

        assertThat(model.getAttribute("keyword")).isNull();
        verify(bookService).listAll(null);
    }

    @SuppressWarnings("unchecked")
    private Map<User, Integer> renderTopUsers() {
        final var model = new ExtendedModelMap();
        controller.viewInHomePage(model, null, USER_ID);
        return (Map<User, Integer>) model.getAttribute("topUsersByBooksRead");
    }

    private static User user(Long id, String name) {
        final var user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }
}
