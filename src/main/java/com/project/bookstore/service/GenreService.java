package com.project.bookstore.service;

import com.project.bookstore.model.Genre;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface GenreService {
    List<Genre> findAll();

    Optional<Genre> findById(Long id);

    /** The genres that have at least one book, for the genre menu. */
    Set<Genre> getAllUsedGenres();

    long count();
}
