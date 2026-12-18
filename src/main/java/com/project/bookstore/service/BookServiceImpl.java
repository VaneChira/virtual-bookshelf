package com.project.bookstore.service;

import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Book;
import com.project.bookstore.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.project.bookstore.model.BookStateEnum.*;
import static java.util.List.of;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {
    // Common filler words that shouldn't be treated as search terms on their own
    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "of", "and", "or", "in", "on", "at", "to", "for", "with", "by");

    private static final int MAX_SUGGESTIONS = 5;

    // Search results: books matching more of the search's words first, then by title
    private static final Comparator<Map.Entry<Book, Integer>> MOST_MATCHED_WORDS_FIRST =
            Map.Entry.<Book, Integer>comparingByValue().reversed()
                    .thenComparing(entry -> entry.getKey().getBookTitle(),
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    // A book is "on a shelf" in any of these states; NONE, or NULL after "Reset progress", is not
    private static final List<Integer> TRACKED_STATES = of(
            WISHLIST.getCode(),
            CURRENTLY_READING.getCode(),
            READ.getCode());

    // How many books the home page's "Recommendations" box shows
    private static final int RECOMMENDATIONS_LIMIT = 12;

    private final BookRepository bookRepository;

    @Override
    public Page<Book> findAll(Pageable pageable) {
        return bookRepository.findAll(pageable);
    }

    @Override
    public Book findBookById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }

    @Override
    public BookSearchResult search(String keyword) {
        return searchRanked(keyword);
    }

    @Override
    public List<Book> findSuggestions(String keyword) {
        return searchRanked(keyword).books().stream().limit(MAX_SUGGESTIONS).toList();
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
        bookRepository.delete(findBookById(id));
        log.info("Book {} deleted", id);
    }

    @Override
    public Book updateBook(Book book, Long id) {
        final var existing = findBookById(id);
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

    /**
     * Books matching any significant word of the search, those matching the most words first;
     * books matching as many words are sorted by title, so the order is the same on every search.
     * Also tells whether some words found no book at all.
     */
    private BookSearchResult searchRanked(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return BookSearchResult.NOTHING;
        }
        final var matchedWords = new HashMap<Book, Integer>();
        var someWordsNotFound = false;
        for (String word : significantWords(keyword)) {
            final var found = bookRepository.search(word);
            someWordsNotFound |= found.isEmpty();
            found.forEach(book -> matchedWords.merge(book, 1, Integer::sum));
        }
        final var books = matchedWords.entrySet().stream()
                .sorted(MOST_MATCHED_WORDS_FIRST)
                .map(Map.Entry::getKey)
                .toList();
        return new BookSearchResult(books, someWordsNotFound && !books.isEmpty());
    }

    /** The search's words without filler words, each once; the whole search when only filler words are left. */
    private static List<String> significantWords(String keyword) {
        final var words = new LinkedHashMap<String, String>(); // lower case -> as typed
        for (String word : keyword.trim().split("\\s+")) {
            final var lowerCase = word.toLowerCase(Locale.ROOT);
            if (!STOPWORDS.contains(lowerCase)) {
                words.putIfAbsent(lowerCase, word);
            }
        }
        return words.isEmpty() ? of(keyword.trim()) : List.copyOf(words.values());
    }
}
