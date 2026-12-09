package com.project.bookstore.service;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Author;
import com.project.bookstore.repository.AuthorRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

import static java.util.List.of;
import static java.util.Optional.ofNullable;

@Service
public class AuthorServiceImpl implements AuthorService {
    private static final int MIN_SUGGESTION_QUERY_LENGTH = 2;

    private final AuthorRepository authorRepository;

    public AuthorServiceImpl(AuthorRepository authorRepo) {
        this.authorRepository = authorRepo;
    }

    @Override
    public Optional<String> findBio(String name) {
        return ofNullable(authorRepository.findByName(BookForm.normalizeName(name)))
                .map(author -> author.getDescription() == null ? "" : author.getDescription());
    }

    @Override
    public List<String> findNameSuggestions(String typed) {
        final var query = BookForm.normalizeName(typed);
        if (query.length() < MIN_SUGGESTION_QUERY_LENGTH) {
            return of();
        }
        return authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc(query).stream()
                .map(Author::getName)
                .toList();
    }

    @Override
    public long count() {
        return authorRepository.count();
    }
}
