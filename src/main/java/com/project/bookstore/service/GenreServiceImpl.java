package com.project.bookstore.service;


import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.GenreRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GenreServiceImpl implements GenreService {
    private final GenreRepository genreRepository;

    public GenreServiceImpl(GenreRepository genreRepo) {
        this.genreRepository = genreRepo;
    }

    @Override
    public List<Genre> findAll() {
        return genreRepository.findAll();
    }
}
