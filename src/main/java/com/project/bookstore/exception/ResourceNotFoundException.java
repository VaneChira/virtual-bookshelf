package com.project.bookstore.exception;

import org.springframework.http.HttpStatus;

/** Something the request names (a book, a user, a review) does not exist. Answered with 404. */
public class ResourceNotFoundException extends BookshelfException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resourceName, Object id) {
        this(resourceName + " " + id + " was not found.");
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
