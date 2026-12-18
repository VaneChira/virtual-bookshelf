package com.project.bookstore.service;

import com.project.bookstore.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Set;

public interface BookService {
    Page<Book> findAll(Pageable pageable);

    /** The book with this id; throws ResourceNotFoundException when there is none. */
    Book findBookById(Long id);

    void saveBook(Book book);

    /** Deletes the book; throws ResourceNotFoundException when there is none with this id. */
    void deleteBookById(Long id);

    /**
     * Copies the given book's details onto the existing book with this id and saves it. A null image
     * URL keeps the current cover. Throws ResourceNotFoundException when there is no such book.
     */
    Book updateBook(Book book, Long id);

    /**
     * Books whose title or author matches any word of the search, filler words like "the" left out
     * (unless the search has nothing else). Empty for a blank search.
     */
    Set<Book> listAll(String keyword);

    /** Like {@link #listAll}, but at most 5 books, for the search box's suggestions. */
    Set<Book> findSuggestions(String keyword);

    /** Up to 12 books the user has on none of their shelves, for the home page's Recommendations. */
    List<Book> getStatelessBooksByUserId(Long userId);

    /** Other books sharing this book's first genre, or an empty list when the book has no genre. */
    List<Book> findRelatedBooks(Book book);

    List<Book> findWishlistByUser(Long userId);

    List<Book> findCurrentlyReadingByUser(Long userId);

    List<Book> findReadByUser(Long userId);

    List<Book> findCurrentlyReadingAndReadByUser(Long userId);
}
