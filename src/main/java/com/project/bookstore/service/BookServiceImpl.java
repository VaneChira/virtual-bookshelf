package com.project.bookstore.service;

import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Book;
import com.project.bookstore.repository.BookRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.project.bookstore.model.BookStateEnum.*;
import static java.util.List.of;

@Slf4j
@Service
public class BookServiceImpl implements BookService {
    // Common filler words that shouldn't be treated as search terms on their own
    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "of", "and", "or", "in", "on", "at", "to", "for", "with", "by");

    private static final int MAX_SUGGESTIONS = 5;

    // A book is "on a shelf" in any of these states; NONE, or NULL after "Reset progress", is not
    private static final List<Integer> TRACKED_STATES = of(
            WISHLIST.getCode(),
            CURRENTLY_READING.getCode(),
            READ.getCode());

    // How many books the home page's "Recommendations" box shows
    private static final int RECOMMENDATIONS_LIMIT = 12;

    private final BookRepository bookRepository;

    public BookServiceImpl(BookRepository bookRepo) {
        this.bookRepository = bookRepo;
    }

    private List<String> significantWords(String keyword) {
        final var words = Arrays.stream(keyword.trim().split("\\s+"))
                .filter(word -> !STOPWORDS.contains(word.toLowerCase()))
                .collect(Collectors.toList());
        return words.isEmpty() ? of(keyword.trim()) : words;
    }

    @Override
    public Page<Book> findAll(Pageable pageable) {
        return bookRepository.findAll(pageable);
    }


    @Override
    public Book findBookById(Long id) {
        final var result = bookRepository.findById(id);
        if (result.isPresent()) {
            return result.get();
        } else {
            throw new ResourceNotFoundException("Book", id);
        }
    }

    @Override
    public Set<Book> listAll(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return Set.of();
        }
        final var results = new HashSet<Book>();
        for (String word : significantWords(keyword)) {
            results.addAll(bookRepository.search(word));
        }
        return results;
    }

    @Override
    public Set<Book> findSuggestions(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return Set.of();
        }
        final var suggestions = new HashSet<Book>();
        for (String word : significantWords(keyword)) {
            suggestions.addAll(bookRepository.findSuggestions(word));
        }
        return suggestions.stream().limit(MAX_SUGGESTIONS).collect(Collectors.toSet());
    }

    @Override
    public List<Book> getStatelessBooksByUserId(Long userId) {
        return bookRepository.findUntrackedByUser(userId, TRACKED_STATES, RECOMMENDATIONS_LIMIT);
    }

    @Override
    public void saveBook(Book book) {
        bookRepository.save(book);

    }

    @Override
    public void deleteBookById(Long id) {
        if (bookRepository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Book", id);
        } else {
            bookRepository.deleteById(id);
            log.info("Book {} deleted", id);
        }
    }

    @Override
    public Book updateBook(Book book, Long id) {
        var existing = bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
        existing.setBookTitle(book.getBookTitle());
        existing.setDescription(book.getDescription());
        existing.setPages(book.getPages());
        existing.setYear(book.getYear());
        existing.setLanguage(book.getLanguage());
        existing.setAuthorInBooks(book.getAuthorInBooks());
        existing.setGenresInBooks(book.getGenresInBooks());
        if (book.getImageUrl() != null) {
            existing.setImageUrl(book.getImageUrl());
        }
        return bookRepository.save(existing);
    }

    @Override
    public List<Book> findRelatedBooks(Book book) {
        return book.getGenresInBooks().stream()
                .findFirst()
                .map(genre -> bookRepository.relatedBooksBasedOnGenre(book.getId(), genre.getType()))
                .orElse(of());
    }

    @Override
    public List<Book> findWishlistByUser(Long userId) {
        return bookRepository.findAllByUserAndStates(userId, of(WISHLIST.getCode()));
    }

    @Override
    public List<Book> findCurrentlyReadingByUser(Long userId) {
        return bookRepository.findAllByUserAndStates(userId, of(CURRENTLY_READING.getCode()));
    }

    @Override
    public List<Book> findReadByUser(Long userId) {
        return bookRepository.findAllByUserAndStates(userId, of(READ.getCode()));
    }

    @Override
    public List<Book> findCurrentlyReadingAndReadByUser(Long userId) {
        return bookRepository.findAllByUserAndStates(userId, of(CURRENTLY_READING.getCode(), READ.getCode()));
    }
}
