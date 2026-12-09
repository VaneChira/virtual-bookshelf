package com.project.bookstore.service;


import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.GenreRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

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

    @Override
    public Optional<Genre> findById(Long id) {
        return genreRepository.findById(id);
    }

    @Override
    public Set<Genre> getAllUsedGenres() {
        return genreRepository.getAllUsedGenres();
    }

    @Override
    public long count() {
        return genreRepository.count();
    }
}
