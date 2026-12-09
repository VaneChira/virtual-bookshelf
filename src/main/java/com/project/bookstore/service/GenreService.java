package com.project.bookstore.service;

import com.project.bookstore.model.Genre;

import java.util.List;
import java.util.Optional;

public interface GenreService {
    List<Genre> findAll();

    Optional<Genre> findById(Long id);
}
