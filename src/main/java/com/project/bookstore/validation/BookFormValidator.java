package com.project.bookstore.validation;

import com.project.bookstore.form.BookForm;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

/**
 * Rules for the admin book form that the annotations on BookForm can't express:
 * one bio per author (not blank, at most 1000 characters) and a cover image when adding a book.
 * Registered in AdminBookViewController with @InitBinder, so @Valid runs it with the annotations.
 */
@Component
public class BookFormValidator implements Validator {

    private static final int AUTHOR_BIO_MAX_LENGTH = 1000;

    // tells Spring which objects this validator can check: only BookForms
    @Override
    public boolean supports(Class<?> clazz) {
        return BookForm.class.isAssignableFrom(clazz);
    }

    // does the checking
    @Override
    public void validate(Object target, Errors errors) {
        final var form = (BookForm) target;
        validateAuthorBios(form, errors);
        validateCoverImage(form, errors);
    }

    private void validateAuthorBios(BookForm form, Errors errors) {
        final var names = form.authorNameList();
        if (names.isEmpty()) {
            return;
        }
        final var bios = form.getAuthorBios();
        if (bios.size() != names.size()) {
            errors.rejectValue("authorBios", "count", "Every author needs a bio");
            return;
        }
        for (int i = 0; i < bios.size(); i++) {
            final var bio = bios.get(i);
            if (bio == null || bio.isBlank()) {
                errors.rejectValue("authorBios[" + i + "]", "required",
                        "A bio for " + names.get(i) + " is required");
            } else if (bio.trim().length() > AUTHOR_BIO_MAX_LENGTH) {
                errors.rejectValue("authorBios[" + i + "]", "tooLong",
                        "The bio for " + names.get(i) + " can be at most " + AUTHOR_BIO_MAX_LENGTH + " characters");
            }
        }
    }

    // a cover is required when adding; when editing, an empty file means "keep the current cover"
    private void validateCoverImage(BookForm form, Errors errors) {
        final var cover = form.getCoverImage();
        if (form.getId() == null && (cover == null || cover.isEmpty())) {
            errors.rejectValue("coverImage", "required", "A cover image is required");
        }
    }
}
