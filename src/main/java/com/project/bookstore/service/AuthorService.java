package com.project.bookstore.service;

import java.util.List;
import java.util.Optional;

public interface AuthorService {
    /**
     * The bio of the author with this exact name (after normalizing it): an empty string when they
     * have no bio yet, an empty Optional when no author has that name.
     */
    Optional<String> findBio(String name);

    /** Names of existing authors containing the typed text (any case, A-Z, at most 8). */
    List<String> findNameSuggestions(String typed);

    long count();
}
