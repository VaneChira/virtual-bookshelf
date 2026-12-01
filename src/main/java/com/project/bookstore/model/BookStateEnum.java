package com.project.bookstore.model;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum BookStateEnum {
    NONE(0, "Set Progress"),
    WISHLIST(1, "Wishlist"),
    CURRENTLY_READING(2, "Currently reading"),
    READ(3, "Read");

    private final int code;
    private final String label;

    BookStateEnum(int code, String label) {
        this.code = code;
        this.label = label;
    }

    // The three is...() methods below answer yes/no questions for the book details page.
    // bookdetails.html calls them: Thymeleaf turns ${bookState.tracked} into isTracked().

    /**
     * Has the user given this book any status (wishlist, reading or read)?
     * <p>
     * Used in bookdetails.html as {@code ${bookState.tracked}} to show the
     * "Reset progress" option, which only makes sense once there is a status to reset.
     */
    public boolean isTracked() {
        return this != NONE;
    }

    /**
     * Is the user reading this book right now?
     * <p>
     * Used in bookdetails.html as {@code ${bookState.currentlyReading}} to show the
     * "Update progress" dropdown, where the user enters the page they are on.
     */
    public boolean isCurrentlyReading() {
        return this == CURRENTLY_READING;
    }

    /**
     * Is the user reading this book, or have they finished it?
     * <p>
     * Used in bookdetails.html as {@code ${bookState.readingOrRead}} to show the
     * progress bar (e.g. "50% done"); a wishlisted or untracked book has no progress.
     */
    public boolean isReadingOrRead() {
        return this == CURRENTLY_READING || this == READ;
    }

    public static BookStateEnum fromInt(Integer code) {
        return Arrays.stream(values())
                .filter(state -> code != null && state.code == code)
                .findFirst()
                .orElse(NONE);
    }

    public static int fromEnumToInt(BookStateEnum bookStateEnum) {
        return bookStateEnum.code;
    }
}
