package com.project.bookstore.UTs.adminUT;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * BookForm.from(Book) fills the edit form: every bio must sit at the same position as its author's
 * name, because the validator and AdminBookService match them by position. Also covers how the
 * comma-separated names are split.
 */
class BookFormUnitTest {

    @Test
    void from_copiesTheSimpleFields_andLeavesTheCoverFileEmpty() {
        final var book = new Book();
        book.setId(42L);
        book.setBookTitle("Origin");
        book.setDescription("A description");
        book.setPages(480L);
        book.setYear(2017);
        book.setLanguage("English");
        book.setImageUrl("https://res.cloudinary.com/demo/origin.jpg");

        final var form = BookForm.from(book);

        assertThat(form.getId()).isEqualTo(42L);
        assertThat(form.getBookTitle()).isEqualTo("Origin");
        assertThat(form.getDescription()).isEqualTo("<p>A description</p>"); // the editor works on paragraphs
        assertThat(form.getPages()).isEqualTo(480L);
        assertThat(form.getYear()).isEqualTo(2017);
        assertThat(form.getLanguage()).isEqualTo("English");
        assertThat(form.getImageUrl()).isEqualTo("https://res.cloudinary.com/demo/origin.jpg");
        assertThat(form.getCoverImage()).isNull();
    }

    @Test
    void from_pairsEachBioWithItsAuthor_inAlphabeticalOrder() {
        final var book = new Book();
        book.setAuthorInBooks(Set.of(author("Dan Brown", "Bio of Dan."), author("Colleen Hoover", "Bio of Colleen.")));

        final var form = BookForm.from(book);

        assertThat(form.getAuthorNames()).isEqualTo("Colleen Hoover, Dan Brown");
        assertThat(form.getAuthorBios()).containsExactly("Bio of Colleen.", "Bio of Dan.");
        // the list the validator and the service use lines up with the bios
        assertThat(form.authorNameList()).containsExactly("Colleen Hoover", "Dan Brown");
    }

    @Test
    void from_usesAnEmptyBio_forAnAuthorWithoutOne() {
        final var book = new Book();
        book.setAuthorInBooks(Set.of(author("Dan Brown", null)));

        assertThat(BookForm.from(book).getAuthorBios()).containsExactly("");
    }

    @Test
    void from_listsGenresByTheirStoredType_notTheCapitalisedDisplayName() {
        // the form value is looked up again with findByType when saving
        final var book = new Book();
        book.setGenresInBooks(Set.of(genre("mystery"), genre("history")));

        assertThat(BookForm.from(book).getGenreNames()).isEqualTo("history, mystery");
    }

    @Test
    void from_handlesABookWithoutAuthorsOrGenres() {
        final var form = BookForm.from(new Book()); // collections are null on a Book built in code

        assertThat(form.getAuthorNames()).isEmpty();
        assertThat(form.getAuthorBios()).isEmpty();
        assertThat(form.getGenreNames()).isEmpty();
    }

    @Test
    void nameLists_areSplitOnCommas_trimmed_withoutEmptiesOrDuplicates() {
        final var form = new BookForm();
        form.setAuthorNames(" Dan Brown ,, Colleen Hoover, Dan Brown ,");
        form.setGenreNames(null);

        assertThat(form.authorNameList()).containsExactly("Dan Brown", "Colleen Hoover");
        assertThat(form.genreNameList()).isEmpty();
    }

    @Test
    void nameLists_collapseSpaces_andTreatNamesDifferingOnlyInCaseAsOne_keepingTheFirstSpelling() {
        final var form = new BookForm();
        form.setAuthorNames("Dan  Brown , dan brown, DAN BROWN,Colleen Hoover");
        form.setGenreNames("History, history ,  Mystery");

        assertThat(form.authorNameList()).containsExactly("Dan Brown", "Colleen Hoover");
        assertThat(form.genreNameList()).containsExactly("History", "Mystery");
    }

    @Test
    void normalizeName_trimsAndCollapsesSpaces() {
        assertThat(BookForm.normalizeName("  Dan   Brown ")).isEqualTo("Dan Brown");
        assertThat(BookForm.normalizeName(null)).isEmpty();
    }

    private static Author author(String name, String bio) {
        final var author = new Author();
        author.setName(name);
        author.setDescription(bio);
        return author;
    }

    private static Genre genre(String type) {
        final var genre = new Genre();
        genre.setType(type);
        return genre;
    }
}
