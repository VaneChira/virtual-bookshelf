package com.project.bookstore.form;

import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

import static java.lang.String.join;
import static java.util.Arrays.stream;
import static java.util.Comparator.comparing;
import static java.util.List.of;
import static java.util.stream.Collectors.joining;

@Getter
@Setter
public class BookForm {
    private Long id;

    @NotBlank
    private String bookTitle;

    @NotBlank
    private String description;

    @NotBlank
    private String language;

    @NotNull
    private Long pages;

    @NotNull
    private Integer year;

    @NotBlank(message = "At least one author is required")
    private String authorNames;

    @NotBlank(message = "At least one genre is required")
    private String genreNames;

    private List<String> authorBios = new ArrayList<>();

    private MultipartFile coverImage;

    private String imageUrl;

    public static BookForm from(Book book) {
        final var form = new BookForm();
        form.setId(book.getId());
        form.setBookTitle(book.getBookTitle());
        form.setDescription(book.getDescription());
        form.setPages(book.getPages());
        form.setYear(book.getYear());
        form.setLanguage(book.getLanguage());
        form.setImageUrl(book.getImageUrl());

        final var authorNames = new ArrayList<String>();
        final var authorBios = new ArrayList<String>();
        for (Author author : sortedAuthors(book)) {
            authorNames.add(author.getName());
            authorBios.add(author.getDescription() == null ? "" : author.getDescription());
        }
        form.setAuthorNames(join(", ", authorNames));
        form.setAuthorBios(authorBios);

        form.setGenreNames(book.getGenresInBooks() == null ? "" : book.getGenresInBooks().stream()
                .map(Genre::getType)
                .sorted()
                .collect(joining(", ")));

        return form;
    }

    private static List<Author> sortedAuthors(Book book) {
        if (book.getAuthorInBooks() == null) {
            return of();
        }
        return book.getAuthorInBooks().stream()
                .sorted(comparing(Author::getName))
                .toList();
    }

    /** The author names typed in Author(s): split on commas, trimmed, no empties, no duplicates, in typed order. */
    public List<String> authorNameList() {
        return splitNames(authorNames);
    }

    /** Same for Genre(s). */
    public List<String> genreNameList() {
        return splitNames(genreNames);
    }

    private static List<String> splitNames(String commaSeparated) {
        if (commaSeparated == null || commaSeparated.isBlank()) {
            return of();
        }
        return stream(commaSeparated.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .distinct()
                .toList();
    }
}
