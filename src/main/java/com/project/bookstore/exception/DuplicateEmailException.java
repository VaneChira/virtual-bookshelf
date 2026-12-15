package com.project.bookstore.exception;

import org.springframework.http.HttpStatus;

/** Registration with an email that already has an account. Answered with 409. */
public class DuplicateEmailException extends BookshelfException {

    public DuplicateEmailException(String email) {
        super("An account with this email already exists: " + email);
    }

    @Override
    public HttpStatus getHttpStatus() {
        return HttpStatus.CONFLICT;
    }
}
