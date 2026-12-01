package com.project.bookstore.service;


import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookStateEnum;

import java.util.List;
import java.util.Map;

public interface BookProgressService {
    List<BookProgress> findAll();

    List<Book> findAllBooksByUserEmail(String email);

    BookProgress save(Long userId, Long bookId, BookStateEnum bookStateEnum);

    BookProgress updatePages(Long userId, Long bookId, Long pages);

    /**
     * How far the user is through each book they are currently reading, as a whole
     * percentage from 0 to 100, keyed by book id. Used for the progress bars on the
     * home page and My Books.
     */
    Map<Long, Long> percentReadOfCurrentlyReadingBooks(Long userId);
}
