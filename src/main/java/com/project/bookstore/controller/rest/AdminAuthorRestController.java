package com.project.bookstore.controller.rest;

import com.project.bookstore.service.AuthorService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.springframework.http.ResponseEntity.notFound;

/**
 * Author lookups behind the admin book form's scripts: name suggestions while typing in
 * Author(s) (js/author-suggestions.js) and filling in an existing author's bio (js/author-bios.js).
 * Under /admin/**, so SecurityConfiguration already restricts it to ROLE_ADMIN.
 */
@RestController
@RequestMapping("/admin/authors")
public class AdminAuthorRestController {

    private final AuthorService authorService;

    public AdminAuthorRestController(AuthorService authorService) {
        this.authorService = authorService;
    }

    /**
     * The bio of the author with this exact name, as plain text: an empty body when they have
     * no bio yet, 404 when no author has that name.
     */
    @GetMapping(value = "/bio", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> authorBio(@RequestParam String name) {
        return authorService.findBio(name)
                .map(ResponseEntity::ok)
                .orElseGet(() -> notFound().build());
    }

    /** Names of existing authors containing the typed text (any case, A-Z, at most 8). */
    @GetMapping(value = "/suggestions", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<String> authorSuggestions(@RequestParam String q) {
        return authorService.findNameSuggestions(q);
    }
}
