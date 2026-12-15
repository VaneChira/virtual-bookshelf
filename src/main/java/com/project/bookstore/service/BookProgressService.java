package com.project.bookstore.service;


import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookStateEnum;

import java.util.Map;

public interface BookProgressService {
    /**
     * Saves the page the user is on. The page must be between 0 and the book's page count
     * (otherwise an InvalidInputException whose message can be shown to the user);
     * reaching the last page marks the book as read. A book without a page count only accepts page 0.
     * Throws ResourceNotFoundException when the user or the book does not exist.
     */
    BookProgress updatePages(Long userId, Long bookId, Long pages);

    /**
     * Puts the book on the user's Read, Currently reading or Wishlist shelf. The page they were on
     * is kept through every change, so going back to Currently reading shows the earlier progress;
     * it starts from 0 only when there was none or the book had been read to its last page.
     */
    BookProgress changeState(Long userId, Long bookId, BookStateEnum newState);

    /** Takes the book off the user's shelves and forgets the page they were on. */
    void resetProgress(Long userId, Long bookId);

    /**
     * How far the user is through each book they are currently reading, as a whole
     * percentage from 0 to 100, keyed by book id. Used for the progress bars on the
     * home page and My Books.
     */
    Map<Long, Long> percentReadOfCurrentlyReadingBooks(Long userId);

    /** The shelf the user has put this book on, or NONE when it is on none of them. */
    BookStateEnum getBookState(Long userId, Long bookId);

    /**
     * How far the user is through this book, as a whole percentage from 0 to 100. A book on the
     * Read shelf counts as 100 whatever page was saved; an untracked book is 0.
     */
    long percentRead(Long userId, Long bookId);

    /** Takes the book off the user's wishlist. A book on another shelf is left where it is. */
    void removeFromWishlist(Long userId, Long bookId);

    /** How many books the user has on the Read shelf. */
    long countReadBooks(Long userId);

    /** How many books the user has on their wishlist. */
    long countWishlistBooks(Long userId);
}
