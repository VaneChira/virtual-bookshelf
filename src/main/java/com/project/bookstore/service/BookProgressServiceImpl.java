package com.project.bookstore.service;

import com.project.bookstore.exception.InvalidInputException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static com.project.bookstore.model.BookStateEnum.*;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.util.stream.Collectors.toMap;

@Service
public class BookProgressServiceImpl implements BookProgressService {
    private final BookProgressRepository bookProgressRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;

    public BookProgressServiceImpl(BookProgressRepository bookProgressRepo, UserRepository userRepo, BookRepository bookRepo) {
        this.bookProgressRepository = bookProgressRepo;
        this.userRepository = userRepo;
        this.bookRepository = bookRepo;
    }

    @Override
    @Transactional
    public BookProgress updatePages(Long userId, Long bookId, Long pages) {
        if (pages == null) {
            throw new InvalidInputException("Enter the page you are on.");
        }
        final var book = findBook(bookId);
        final var user = findUser(userId);
        // a book without a page count only has page 0 to accept
        final var totalPages = book.getPages() == null ? 0L : book.getPages();
        if (pages < 0 || pages > totalPages) {
            throw new InvalidInputException("Enter a page between 0 and " + totalPages + ".");
        }
        // reaching the last page finishes the book (a book without a page count never does that way)
        final var state = totalPages > 0 && pages.equals(totalPages) ? READ : CURRENTLY_READING;
        final var bookPagesProgress = BookProgress.builder()
                .bookProgressKey(new BookProgressKey(userId, bookId))
                .book(book)
                .user(user)
                .progressPage(pages)
                .bookState(state.getCode())
                .build();
        return bookProgressRepository.save(bookPagesProgress);
    }

    @Override
    @Transactional
    public BookProgress changeState(Long userId, Long bookId, BookStateEnum newState) {
        final var book = findBook(bookId);
        final var key = new BookProgressKey(userId, bookId);
        final var progress = bookProgressRepository.findById(key).orElseGet(() -> BookProgress.builder()
                .bookProgressKey(key)
                .book(book)
                .user(findUser(userId))
                .build());

        progress.setBookState(newState.getCode());
        // the page is kept through Read and Wishlist; reading (again) starts over only when there
        // is no page to go back to, or the book had already been read to the end
        if (newState == CURRENTLY_READING && !isPartWayThrough(progress.getProgressPage(), book.getPages())) {
            progress.setProgressPage(0L);
        }
        return bookProgressRepository.save(progress);
    }

    @Override
    @Transactional
    public void resetProgress(Long userId, Long bookId) {
        bookProgressRepository.findById(new BookProgressKey(userId, bookId)).ifPresent(progress -> {
            progress.setBookState(null);
            progress.setProgressPage(null);
            bookProgressRepository.save(progress);
        });
    }

    private static boolean isPartWayThrough(Long page, Long totalPages) {
        return page != null && page > 0 && totalPages != null && page < totalPages;
    }

    @Override
    public Map<Long, Long> percentReadOfCurrentlyReadingBooks(Long userId) {
        return bookProgressRepository.findAllByUserIdAndBookState(userId, CURRENTLY_READING.getCode()).stream()
                .collect(toMap(
                        progress -> progress.getBook().getId(),
                        progress -> percentageRead(progress.getProgressPage(), progress.getBook().getPages())));
    }

    @Override
    public BookStateEnum getBookState(Long userId, Long bookId) {
        return bookProgressRepository.findById(new BookProgressKey(userId, bookId))
                .map(BookProgress::getBookState)
                .map(BookStateEnum::fromInt)
                .orElse(NONE);
    }

    @Override
    public long percentRead(Long userId, Long bookId) {
        return bookProgressRepository.findById(new BookProgressKey(userId, bookId))
                .map(progress -> fromInt(progress.getBookState()) == READ
                        ? 100L
                        : percentageRead(progress.getProgressPage(), progress.getBook().getPages()))
                .orElse(0L);
    }

    @Override
    @Transactional
    public void removeFromWishlist(Long userId, Long bookId) {
        bookProgressRepository.findById(new BookProgressKey(userId, bookId))
                .filter(progress -> fromInt(progress.getBookState()) == WISHLIST)
                .ifPresent(bookProgressRepository::delete);
    }

    private Book findBook(Long bookId) {
        return bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book", bookId));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    /**
     * Whole percentage of the book read, kept between 0 and 100. No pages read yet (null)
     * or a book without a page count gives 0.
     */
    static long percentageRead(Long pagesRead, Long totalPages) {
        if (pagesRead == null || totalPages == null || totalPages <= 0) {
            return 0;
        }
        return max(0, min(100, pagesRead * 100 / totalPages));
    }

    @Override
    public long countReadBooks(Long userId) {
        return bookProgressRepository.countByUserIdAndBookState(userId, READ.getCode());
    }

    @Override
    public long countWishlistBooks(Long userId) {
        return bookProgressRepository.countByUserIdAndBookState(userId, WISHLIST.getCode());
    }
}
