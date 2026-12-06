package com.project.bookstore.controller.rest;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Author;
import com.project.bookstore.repository.AuthorRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static java.util.List.of;
import static org.springframework.http.ResponseEntity.notFound;
import static org.springframework.http.ResponseEntity.ok;

/**
 * Author lookups behind the admin book form's scripts: name suggestions while typing in
 * Author(s) (js/author-suggestions.js) and filling in an existing author's bio (js/author-bios.js).
 * Under /admin/**, so SecurityConfiguration already restricts it to ROLE_ADMIN.
 */
@RestController
@RequestMapping("/admin/authors")
public class AdminAuthorRestController {

    private static final int MIN_SUGGESTION_QUERY_LENGTH = 2;

    private final AuthorRepository authorRepository;

    public AdminAuthorRestController(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    /**
     * The bio of the author with this exact name, as plain text: an empty body when they have
     * no bio yet, 404 when no author has that name.
     */
    @GetMapping(value = "/bio", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> authorBio(@RequestParam String name) {
        final var author = authorRepository.findByName(BookForm.normalizeName(name));
        if (author == null) {
            return notFound().build();
        }
        return ok(author.getDescription() == null ? "" : author.getDescription());
    }

    /** Names of existing authors containing the typed text (any case, A-Z, at most 8). */
    @GetMapping(value = "/suggestions", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<String> authorSuggestions(@RequestParam String q) {
        final var query = BookForm.normalizeName(q);
        if (query.length() < MIN_SUGGESTION_QUERY_LENGTH) {
            return of();
        }
        return authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc(query).stream()
                .map(Author::getName)
                .toList();
    }
}
