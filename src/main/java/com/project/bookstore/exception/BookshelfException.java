package com.project.bookstore.exception;

import org.springframework.http.HttpStatus;

/**
 * Base for the app's own exceptions. The message is written for the reader: GlobalExceptionHandler
 * shows it on the error page, with {@link #getHttpStatus()} as the response status.
 */
public abstract class BookshelfException extends RuntimeException {

    protected BookshelfException(String message) {
        super(message);
    }

    public abstract HttpStatus getHttpStatus();
}
