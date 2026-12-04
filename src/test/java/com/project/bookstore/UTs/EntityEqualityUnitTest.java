package com.project.bookstore.UTs;

import com.project.bookstore.model.Book;
import com.project.bookstore.model.User;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pins how Book and User decide equality: by database id only.
 * <p>
 * Different Book or User objects for the same row (e.g. loaded by two queries outside a shared
 * Hibernate session) must count as the same, whatever their other fields say. An unsaved entity
 * (id null) must only equal itself, and the hash must not change when the id is assigned on the
 * first save, or a HashSet holding the entity would lose track of it.
 */
class EntityEqualityUnitTest {

    @Test
    void books_withTheSameId_areEqual_evenWhenOtherFieldsDiffer() {
        final var loaded = book(5L, "Origin");
        final var edited = book(5L, "Origin (2nd edition)");

        assertThat(loaded).isEqualTo(edited);
        assertThat(loaded.hashCode()).isEqualTo(edited.hashCode());
    }

    @Test
    void books_withDifferentIds_areNotEqual_evenWithTheSameTitle() {
        assertThat(book(1L, "Origin")).isNotEqualTo(book(2L, "Origin"));
    }

    @Test
    void unsavedBooks_areOnlyEqualToThemselves() {
        final var first = book(null, "Origin");
        final var second = book(null, "Origin");

        assertThat(first).isEqualTo(first);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void book_isNotEqualToNull_orToAnotherType() {
        final var book = book(1L, "Origin");
        final var user = new User();
        user.setId(1L);

        assertThat(book).isNotEqualTo(null);
        assertThat(book).isNotEqualTo(user);
    }

    /** Hibernate proxies are subclasses whose own fields stay empty; only getters work. */
    @Test
    void book_equalsASubclassWithTheSameId_likeAHibernateProxy() {
        final var proxyLike = new Book() {
            @Override
            public Long getId() {
                return 5L;
            }
        };

        assertThat(book(5L, "Origin")).isEqualTo(proxyLike);
    }

    @Test
    void book_isStillFoundInAHashSet_afterItsIdIsAssignedOnSave() {
        final var book = book(null, "Origin");
        final var set = new HashSet<Book>();
        set.add(book);

        book.setId(42L);

        assertThat(set).contains(book);
        assertThat(set.remove(book)).isTrue();
    }

    @Test
    void users_withTheSameId_areEqual_andUnsavedUsersAreOnlyEqualToThemselves() {
        final var loaded = user(3L, "Anne");
        final var renamed = user(3L, "Annie");
        final var unsaved = user(null, "Anne");

        assertThat(loaded).isEqualTo(renamed);
        assertThat(loaded.hashCode()).isEqualTo(renamed.hashCode());
        assertThat(unsaved).isNotEqualTo(user(null, "Anne"));
        // used to throw NullPointerException: the old equals called id.equals(...) on a null id
        assertThat(unsaved).isNotEqualTo(loaded);
    }

    private static Book book(Long id, String title) {
        final var book = new Book();
        book.setId(id);
        book.setBookTitle(title);
        return book;
    }

    private static User user(Long id, String name) {
        final var user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }
}
