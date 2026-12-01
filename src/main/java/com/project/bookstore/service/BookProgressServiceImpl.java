package com.project.bookstore.service;

import com.project.bookstore.exception.PreconditionFailedException;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BookProgressServiceImpl implements BookProgressService {
    @Autowired
    BookProgressRepository bookProgressRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    BookRepository bookRepository;

    @Override
    public List<BookProgress> findAll() {
        return bookProgressRepository.findAll();
    }

    @Override
    public List<Book> findAllBooksByUserEmail(String email) {
        final var progresses = bookProgressRepository.findAllByUserEmail(email);
        final var bookList = new ArrayList<Book>();
        for (BookProgress bookProgress : progresses) {
            bookList.add(bookProgress.getBook());
        }
        return bookList;
    }

    @Override
    public BookProgress save(Long userId, Long bookId, BookStateEnum bookStateEnum) {
        final var optUser = userRepository.findById(userId);
        final var optBook = bookRepository.findById(bookId);
        if (optUser.isPresent() && optBook.isPresent()) {
            final var bookProgress = BookProgress.builder()
                    .bookProgressKey(new BookProgressKey(userId, bookId))
                    .book(optBook.get())
                    .user(optUser.get())
                    .bookState(BookStateEnum.fromEnumToInt(bookStateEnum))
                    .build();
            return bookProgressRepository.save(bookProgress);
        } else {
            throw new PreconditionFailedException("User or book id invalid", "");
        }
    }

    @Override
    public BookProgress updatePages(Long userId, Long bookId, Long pages) {
        final var optUser = userRepository.findById(userId);
        final var optBook = bookRepository.findById(bookId);
        if (optUser.isPresent() && optBook.isPresent()) {
            if (pages < 0 || pages > optBook.get().getPages()) {
                throw new PreconditionFailedException("Number of pages not in range for this book", "Pages error");
            }
            final var bookPagesProgress = BookProgress.builder()
                    .bookProgressKey(new BookProgressKey(userId, bookId))
                    .book(optBook.get())
                    .user(optUser.get())
                    .progressPage(pages)
                    .bookState(BookStateEnum.fromEnumToInt(BookStateEnum.CURRENTLY_READING))
                    .build();
            return bookProgressRepository.save(bookPagesProgress);
        }
        return null;
    }

    @Override
    public Map<Long, Long> percentReadOfCurrentlyReadingBooks(Long userId) {
        final var readingCode = BookStateEnum.fromEnumToInt(BookStateEnum.CURRENTLY_READING);
        return bookProgressRepository.findAllByUserIdAndBookState(userId, readingCode).stream()
                .collect(Collectors.toMap(
                        progress -> progress.getBook().getId(),
                        progress -> percentageRead(progress.getProgressPage(), progress.getBook().getPages())));
    }

    /**
     * Whole percentage of the book read, kept between 0 and 100. No pages read yet (null)
     * or a book without a page count gives 0.
     */
    static long percentageRead(Long pagesRead, Long totalPages) {
        if (pagesRead == null || totalPages == null || totalPages <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, pagesRead * 100 / totalPages));
    }
}
