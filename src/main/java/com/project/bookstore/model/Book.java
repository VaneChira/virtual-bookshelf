package com.project.bookstore.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.project.bookstore.util.DescriptionFormatter;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "book")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotBlank
    @Column(name = "book_title")
    private String bookTitle;

    @ManyToMany
    @JoinTable(
            name = "books_author",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    @JsonIgnoreProperties("booksForAuthors")
    @OrderBy("name")
    Set<Author> authorInBooks;

    @NotBlank
    @Column(name = "description")
    private String description;

    @ManyToMany
    @JoinTable(
            name = "genres_in_books",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id"))
    @JsonIgnoreProperties("booksForGenre")
    @OrderBy("type")
    Set<Genre> genresInBooks;

    @Column(name = "image_url")
    private String imageUrl;

    @NotNull
    @Column(name = "pages")
    private Long pages;

    @NotNull
    @Column(name = "year")
    private Integer year;

    @NotBlank
    @Column(name = "language")
    private String language;

    /** The description without its paragraph/formatting markup, for places that show only a few lines of it. */
    @JsonIgnore
    public String getDescriptionText() {
        return DescriptionFormatter.toPlainText(description);
    }

    @Override
    public String toString() {
        return "Book{" +
                "id=" + id +
                ", bookTitle='" + bookTitle + '\'' +
                ", description='" + description + '\'' +
                ", genresInBooks=" + genresInBooks +
                ", imageUrl='" + imageUrl + '\'' +
                ", pages=" + pages +
                ", year=" + year +
                ", language='" + language + '\'' +
                '}';
    }

    /**
     * Two books are equal when they are the same database row, i.e. have the same id.
     * <p>
     * Only the id is compared: the other fields can change, and authorInBooks/genresInBooks are
     * lazy, so touching them here would run extra queries (or throw outside a session).
     * {@code instanceof} and {@code other.getId()} keep this working for Hibernate proxies,
     * which are subclasses whose fields stay empty. A book not saved yet (id null) is only
     * equal to itself.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Book)) {
            return false;
        }
        final Book other = (Book) o;
        return id != null && id.equals(other.getId());
    }

    /**
     * Constant on purpose: the id is null until the first save and set afterwards, so a hash
     * built from it would change while the book sits in a HashSet, and the set could no
     * longer find it.
     */
    @Override
    public int hashCode() {
        return Book.class.hashCode();
    }
}
