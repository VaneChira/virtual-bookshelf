package com.project.bookstore.UTs.bookUT;

import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.service.BookServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link BookServiceImpl}: BookRepository is fully mocked, no
 * Spring context and no database.
 */
@ExtendWith(MockitoExtension.class)
class BookServiceImplUnitTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookServiceImpl bookService;

    @Test
    void search_returnsBooksMatchingTitle_whenKeywordMatchesABookTitle() {
        final var book = new Book();
        book.setId(1L);
        book.setBookTitle("The Great Gatsby");
        when(bookRepository.search("Gatsby")).thenReturn(Set.of(book));

        final var result = bookService.search("Gatsby").books();

        assertThat(result).containsExactly(book);
        verify(bookRepository).search("Gatsby");
    }

    @Test
    void search_returnsBooksMatchingAuthor_whenKeywordMatchesAnAuthorName() {
        final var author = new Author();
        author.setId(2L);
        author.setName("Agatha Christie");
        final var book = new Book();
        book.setId(3L);
        book.setBookTitle("Murder on the Orient Express");
        book.setAuthorInBooks(Set.of(author));
        when(bookRepository.search("Agatha")).thenReturn(Set.of(book));

        final var result = bookService.search("Agatha").books();

        assertThat(result).containsExactly(book);
        verify(bookRepository).search("Agatha");
    }

    @Test
    void search_ignoresStopwords_whenKeywordHasMultipleWords() {
        final var book = new Book();
        book.setId(7L);
        book.setBookTitle("Origin");
        when(bookRepository.search("origin")).thenReturn(Set.of(book));

        final var result = bookService.search("the origin").books();

        assertThat(result).containsExactly(book);
        verify(bookRepository).search("origin");
        verify(bookRepository, never()).search("the");
    }

    @Test
    void search_searchesWholeKeyword_whenEveryWordIsAStopword() {
        when(bookRepository.search("the")).thenReturn(Set.of());

        final var result = bookService.search("the").books();

        assertThat(result).isEmpty();
        verify(bookRepository).search("the");
    }

    @Test
    void search_returnsEmptyList_whenKeywordIsBlank_withoutQueryingRepository() {
        final var result = bookService.search("   ").books();

        assertThat(result).isEmpty();
        verify(bookRepository, never()).search(any());
        verify(bookRepository, never()).findAll();
    }

    @Test
    void search_returnsEmptyList_whenKeywordIsNull_withoutQueryingRepository() {
        final var result = bookService.search(null).books();

        assertThat(result).isEmpty();
        verify(bookRepository, never()).search(any());
        verify(bookRepository, never()).findAll();
    }

    @Test
    void findSuggestions_returnsMatchingBooks_whenKeywordProvided() {
        final var book = new Book();
        book.setId(5L);
        book.setBookTitle("The Hobbit");
        when(bookRepository.search("Hobbit")).thenReturn(Set.of(book));

        final var result = bookService.findSuggestions("Hobbit");

        assertThat(result).containsExactly(book);
        verify(bookRepository).search("Hobbit");
    }

    @Test
    void findSuggestions_ignoresStopwords_whenKeywordHasMultipleWords() {
        final var book = new Book();
        book.setId(6L);
        book.setBookTitle("Origin");
        when(bookRepository.search("origin")).thenReturn(Set.of(book));

        final var result = bookService.findSuggestions("the origin");

        assertThat(result).containsExactly(book);
        verify(bookRepository).search("origin");
        verify(bookRepository, never()).search("the");
    }

    @Test
    void findSuggestions_capsResultsAtFive_whenMoreThanFiveMatchesFound() {
        final var books = IntStream.rangeClosed(1, 7)
                .mapToObj(i -> {
                    final var book = new Book();
                    book.setId((long) i);
                    book.setBookTitle("Book " + i);
                    return book;
                })
                .collect(Collectors.toSet());
        when(bookRepository.search("book")).thenReturn(books);

        final var result = bookService.findSuggestions("book");

        assertThat(result).hasSize(5);
    }

    @Test
    void findSuggestions_returnsEmptyList_whenKeywordIsBlank_withoutQueryingRepository() {
        final var result = bookService.findSuggestions("   ");

        assertThat(result).isEmpty();
        verify(bookRepository, never()).search(any());
    }

    @Test
    void findSuggestions_returnsEmptyList_whenKeywordIsNull_withoutQueryingRepository() {
        final var result = bookService.findSuggestions(null);

        assertThat(result).isEmpty();
        verify(bookRepository, never()).search(any());
    }

    /**
     * The filtering itself happens in SQL (see BookRepositoryIntegrationTest); the service only
     * decides the rules: books in states 1-3 (wishlist, reading, read) count as on a shelf, and
     * at most 12 are recommended. The codes are bare numbers on purpose: they are what
     * user_book.book_state stores.
     */
    @Test
    void getStatelessBooksByUserId_asksForTwelveBooksNotOnAnyOfTheUsersShelves() {
        final var recommended = List.of(book(1L), book(3L));
        when(bookRepository.findUntrackedByUser(9L, List.of(1, 2, 3), 12)).thenReturn(recommended);

        assertThat(bookService.getStatelessBooksByUserId(9L)).isSameAs(recommended);
    }

    /**
     * Uses separate Book objects with the same id, which is what two queries return when they
     * do not share a Hibernate session. Only passes because Book#equals compares ids.
     */
    @Test
    void search_returnsABookOnce_whenSeveralWordsFindItAsDifferentObjects() {
        when(bookRepository.search("silent")).thenReturn(Set.of(book(4L)));
        when(bookRepository.search("patient")).thenReturn(Set.of(book(4L)));

        final var result = bookService.search("the silent patient").books();

        assertThat(result).extracting(Book::getId).containsExactly(4L);
    }

    private static Book book(Long id) {
        final var book = new Book();
        book.setId(id);
        return book;
    }

    @Test
    void findRelatedBooks_looksForOtherBooksOfTheBooksGenre() {
        final var genre = new Genre();
        genre.setType("fantasy");
        final var book = new Book();
        book.setId(1L);
        book.setGenresInBooks(Set.of(genre));
        final var related = List.of(new Book());
        when(bookRepository.relatedBooksBasedOnGenre(1L, "fantasy")).thenReturn(related);

        assertThat(bookService.findRelatedBooks(book)).isSameAs(related);
    }

    @Test
    void findRelatedBooks_isEmpty_whenTheBookHasNoGenre() {
        final var book = new Book();
        book.setId(1L);
        book.setGenresInBooks(Set.of());

        assertThat(bookService.findRelatedBooks(book)).isEmpty();
        verify(bookRepository, never()).relatedBooksBasedOnGenre(any(), any());
    }

    @Test
    void search_putsBooksMatchingMoreOfTheWordsFirst() {
        final var inferno = book(1L, "Inferno");
        final var origin = book(2L, "Origin");
        when(bookRepository.search("dan")).thenReturn(Set.of(inferno, origin));
        when(bookRepository.search("brown")).thenReturn(Set.of(inferno, origin));
        when(bookRepository.search("origin")).thenReturn(Set.of(origin));

        assertThat(bookService.search("dan brown origin").books()).containsExactly(origin, inferno);
    }

    @Test
    void search_sortsBooksMatchingAsManyWordsByTitle_ignoringCase() {
        final var zebra = book(1L, "Zebra");
        final var apple = book(2L, "apple");
        final var mango = book(3L, "Mango");
        when(bookRepository.search("fruit")).thenReturn(Set.of(zebra, apple, mango));

        assertThat(bookService.search("fruit").books()).containsExactly(apple, mango, zebra);
    }

    @Test
    void search_searchesARepeatedWordOnce_soItDoesNotCountTwice() {
        when(bookRepository.search("Dune")).thenReturn(Set.of(book(1L, "Dune")));

        bookService.search("Dune dune").books();

        verify(bookRepository).search("Dune");
        verify(bookRepository, never()).search("dune");
    }

    @Test
    void search_saysSomeWordsWereNotFound_whenAWordMatchesNoBook() {
        final var origin = book(1L, "Origin");
        when(bookRepository.search("dan")).thenReturn(Set.of(origin));
        when(bookRepository.search("bitman")).thenReturn(Set.of());

        final var result = bookService.search("dan bitman");

        assertThat(result.books()).containsExactly(origin);
        assertThat(result.someWordsNotFound()).isTrue();
    }

    @Test
    void search_doesNotSaySomeWordsWereNotFound_whenEveryWordMatchesABook() {
        when(bookRepository.search("dan")).thenReturn(Set.of(book(1L, "Origin")));
        when(bookRepository.search("fry")).thenReturn(Set.of(book(3L, "Mythos")));

        assertThat(bookService.search("dan fry").someWordsNotFound()).isFalse();
    }

    @Test
    void search_doesNotSaySomeWordsWereNotFound_whenNoWordMatchesABook() {
        // nothing found at all: the page shows its "No results found" message instead
        when(bookRepository.search("bitman")).thenReturn(Set.of());

        final var result = bookService.search("bitman");

        assertThat(result.books()).isEmpty();
        assertThat(result.someWordsNotFound()).isFalse();
    }

    @Test
    void search_doesNotCountASkippedFillerWordAsNotFound() {
        when(bookRepository.search("origin")).thenReturn(Set.of(book(1L, "Origin")));

        assertThat(bookService.search("the origin").someWordsNotFound()).isFalse();
    }

    @Test
    void findSuggestions_keepsTheBooksMatchingTheMostWords_whenMoreThanFiveMatch() {
        final var books = IntStream.rangeClosed(1, 7)
                .mapToObj(i -> book((long) i, "Book " + i))
                .collect(Collectors.toSet());
        final var bestMatch = book(7L, "Book 7");
        when(bookRepository.search("book")).thenReturn(books);
        when(bookRepository.search("seven")).thenReturn(Set.of(bestMatch));

        final var result = bookService.findSuggestions("book seven");

        assertThat(result).hasSize(5).first().isEqualTo(bestMatch);
    }

    private static Book book(Long id, String title) {
        final var book = book(id);
        book.setBookTitle(title);
        return book;
    }

    @Test
    void findBookById_returnsTheBook_whenItExists() {
        final var book = book(1L);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        assertThat(bookService.findBookById(1L)).isSameAs(book);
    }

    @Test
    void findBookById_throwsResourceNotFound_whenNoBookHasThatId() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.findBookById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteBookById_deletesTheBook_whenItExists() {
        final var book = book(1L);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        bookService.deleteBookById(1L);

        verify(bookRepository).delete(book);
    }

    @Test
    void deleteBookById_throwsResourceNotFound_andDeletesNothing_whenNoBookHasThatId() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.deleteBookById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(bookRepository, never()).delete(any());
        verify(bookRepository, never()).deleteById(any());
    }
}
