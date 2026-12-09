package com.project.bookstore.service;

import com.project.bookstore.exception.PreconditionFailedException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
            final var totalPages = optBook.get().getPages();
            if (pages == null) {
                throw new PreconditionFailedException("Enter the page you are on.", "Pages error");
            }
            if (pages < 0 || pages > totalPages) {
                throw new PreconditionFailedException("Enter a page between 0 and " + totalPages + ".", "Pages error");
            }
            // reaching the last page finishes the book (a book without a page count never does that way)
            final var state = totalPages > 0 && pages.equals(totalPages)
                    ? BookStateEnum.READ
                    : BookStateEnum.CURRENTLY_READING;
            final var bookPagesProgress = BookProgress.builder()
                    .bookProgressKey(new BookProgressKey(userId, bookId))
                    .book(optBook.get())
                    .user(optUser.get())
                    .progressPage(pages)
                    .bookState(BookStateEnum.fromEnumToInt(state))
                    .build();
            return bookProgressRepository.save(bookPagesProgress);
        }
        return null;
    }

    @Override
    public BookProgress changeState(Long userId, Long bookId, BookStateEnum newState) {
        final var book = bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Did not find book id - " + bookId, Book.class.getSimpleName()));
        final var key = new BookProgressKey(userId, bookId);
        final var progress = bookProgressRepository.findById(key).orElseGet(() -> BookProgress.builder()
                .bookProgressKey(key)
                .book(book)
                .user(userRepository.findById(userId)
                        .orElseThrow(() -> new PreconditionFailedException("User id invalid", "")))
                .build());

        progress.setBookState(BookStateEnum.fromEnumToInt(newState));
        // the page is kept through Read and Wishlist; reading (again) starts over only when there
        // is no page to go back to, or the book had already been read to the end
        if (newState == BookStateEnum.CURRENTLY_READING && !isPartWayThrough(progress.getProgressPage(), book.getPages())) {
            progress.setProgressPage(0L);
        }
        return bookProgressRepository.save(progress);
    }

    @Override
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
        final var readingCode = BookStateEnum.fromEnumToInt(BookStateEnum.CURRENTLY_READING);
        return bookProgressRepository.findAllByUserIdAndBookState(userId, readingCode).stream()
                .collect(Collectors.toMap(
                        progress -> progress.getBook().getId(),
                        progress -> percentageRead(progress.getProgressPage(), progress.getBook().getPages())));
    }

    @Override
    public BookStateEnum getBookState(Long userId, Long bookId) {
        return bookProgressRepository.findById(new BookProgressKey(userId, bookId))
                .map(BookProgress::getBookState)
                .map(BookStateEnum::fromInt)
                .orElse(BookStateEnum.NONE);
    }

    @Override
    public long percentRead(Long userId, Long bookId) {
        return bookProgressRepository.findById(new BookProgressKey(userId, bookId))
                .map(progress -> BookStateEnum.fromInt(progress.getBookState()) == BookStateEnum.READ
                        ? 100L
                        : percentageRead(progress.getProgressPage(), progress.getBook().getPages()))
                .orElse(0L);
    }

    @Override
    public void removeFromWishlist(Long userId, Long bookId) {
        bookProgressRepository.deleteById(new BookProgressKey(userId, bookId));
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
