package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Book;
import com.project.bookstore.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * CRUD coverage for {@link BookRepository} against the real database.
 * <p>
 * An integration test despite its former name: it extends {@link BaseTest}, so it
 * boots the Spring context and the MySQL container rather than mocking anything.
 * <p>
 * Both tests restore what they touch — the insert case deletes its book and asserts
 * the count returns to where it started, and the update case writes the seeded title
 * back — so they stay order-independent against the shared container.
 */
public class BookRepositoryIntegrationTest extends BaseTest {
    @Autowired
    private BookRepository bookRepository;

    @Test
    void when_insertNewBook_then_countIncreases() {
        final var countAll = bookRepository.findAll().size();
        final var newBook = new Book();
        newBook.setBookTitle("Test Book");
        newBook.setDescription("A test description.");
        newBook.setPages(200L);
        newBook.setYear(2020);
        newBook.setLanguage("English");
        final var addedBook = bookRepository.save(newBook);
        final var countAfterAdd = bookRepository.findAll().size();
        assert (countAll + 1 == countAfterAdd);

        bookRepository.deleteById(addedBook.getId());
        final var countAfterDelete = bookRepository.findAll().size();
        assert (countAll == countAfterDelete);
    }

    @Test
    void when_updateBookTitle_then_accessIt() {
        final var book = bookRepository.findById(BOOK_ID).get();
        final var originalTitle = book.getBookTitle();
        book.setBookTitle("new Title");
        final var updatedBook = bookRepository.save(book);
        assert (!updatedBook.getBookTitle().equals(originalTitle));

        //revert changes
        updatedBook.setBookTitle("Origin");
        bookRepository.save(updatedBook);
    }
}
