package com.project.bookstore.exception;

import org.springframework.http.HttpStatus;

/** The request's input is not accepted, e.g. a page outside the book. Answered with 400. */
public class InvalidInputException extends BookshelfException {

    public InvalidInputException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
