package com.project.bookstore.UTs.adminUT;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.validation.BookFormValidator;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * BookFormValidator's rules: one non-blank bio of at most 1000 characters per author, each error on
 * its own bio box, and a cover image when adding (but not when editing) a book.
 */
class BookFormValidatorUnitTest {

    private final BookFormValidator validator = new BookFormValidator();

    @Test
    void supportsOnlyBookForms() {
        assertThat(validator.supports(BookForm.class)).isTrue();
        assertThat(validator.supports(String.class)).isFalse();
    }

    @Test
    void aValidNewBook_hasNoErrors() {
        assertThat(validate(newBook("Dan Brown, Colleen Hoover", "Bio of Dan.", "Bio of Colleen.")).hasErrors()).isFalse();
    }

    @Test
    void fewerBiosThanAuthors_isAnErrorOnTheBioList() {
        final var errors = validate(newBook("Dan Brown, Colleen Hoover", "Bio of Dan."));

        assertThat(errors.getFieldError("authorBios")).isNotNull();
        assertThat(errors.getFieldError("authorBios").getDefaultMessage()).isEqualTo("Every author needs a bio");
    }

    @Test
    void noAuthors_isNotReportedAsABioError_too() {
        // @NotBlank on authorNames already says "At least one author is required"
        final var errors = validate(newBook(""));

        assertThat(errors.hasFieldErrors("authorBios")).isFalse();
        assertThat(errors.getErrorCount()).isZero();
    }

    @Test
    void aBlankBio_isAnErrorOnThatBio_namingItsAuthor() {
        final var errors = validate(newBook("Dan Brown, Colleen Hoover", "Bio of Dan.", "   "));

        assertThat(errors.getFieldError("authorBios[0]")).isNull();
        assertThat(errors.getFieldError("authorBios[1]").getDefaultMessage())
                .isEqualTo("A bio for Colleen Hoover is required");
    }

    @Test
    void aBioLongerThan1000Characters_isAnError() {
        final var errors = validate(newBook("Dan Brown", "x".repeat(1001)));

        assertThat(errors.getFieldError("authorBios[0]").getDefaultMessage())
                .isEqualTo("The bio for Dan Brown can be at most 1000 characters");
    }

    @Test
    void aBioOfExactly1000Characters_isFine_evenWithSpacesAround() {
        assertThat(validate(newBook("Dan Brown", "x".repeat(1000))).hasErrors()).isFalse();
        assertThat(validate(newBook("Dan Brown", "  " + "x".repeat(1000) + "  ")).hasErrors()).isFalse(); // trimmed
    }

    @Test
    void addingABook_withoutACover_isAnError() {
        final var form = newBook("Dan Brown", "A bio.");
        form.setCoverImage(null);

        assertThat(validate(form).getFieldError("coverImage").getDefaultMessage()).isEqualTo("A cover image is required");
    }

    @Test
    void addingABook_withAnEmptyFile_isAnError() {
        // a file input with nothing chosen still sends an empty part
        final var form = newBook("Dan Brown", "A bio.");
        form.setCoverImage(new MockMultipartFile("coverImage", "", "application/octet-stream", new byte[0]));

        assertThat(validate(form).hasFieldErrors("coverImage")).isTrue();
    }

    @Test
    void editingABook_withoutANewCover_isFine() {
        final var form = newBook("Dan Brown", "A bio.");
        form.setId(42L);
        form.setCoverImage(null);

        assertThat(validate(form).hasErrors()).isFalse();
    }

    private Errors validate(BookForm form) {
        final var errors = new BeanPropertyBindingResult(form, "book");
        validator.validate(form, errors);
        return errors;
    }

    /** An add-book form (no id) with a cover, the given authors and bios. */
    private static BookForm newBook(String authorNames, String... bios) {
        final var form = new BookForm();
        form.setAuthorNames(authorNames);
        form.setAuthorBios(new ArrayList<>(List.of(bios)));
        form.setCoverImage(new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "bytes".getBytes()));
        return form;
    }
}
