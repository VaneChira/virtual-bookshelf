package com.project.bookstore.service;

import com.project.bookstore.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Set;

public interface BookService {
     Page<Book> findAll(Pageable pageable);

     Book findBookById(Long id);

     void saveBook(Book book);

     void deleteBookById(Long id);

     Book updateBook(Book book, Long id);

    Set<Book> listAll(String keyword);

    Set<Book> findSuggestions(String keyword);

    List<Book> getStatelessBooksByUserId(Long userId);

    /** Other books sharing this book's first genre, or an empty list when the book has no genre. */
    List<Book> findRelatedBooks(Book book);

    List<Book> findWishlistByUser(Long userId);

    List<Book> findCurrentlyReadingByUser(Long userId);

    List<Book> findReadByUser(Long userId);

    List<Book> findCurrentlyReadingAndReadByUser(Long userId);
}
