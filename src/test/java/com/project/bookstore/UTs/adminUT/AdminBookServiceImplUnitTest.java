package com.project.bookstore.UTs.adminUT;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import com.project.bookstore.service.AdminBookServiceImpl;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.CloudinaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.util.Optional;

/**
 * AdminBookServiceImpl turns a validated BookForm into a saved Book: existing authors/genres are
 * reused and new ones created, each author gets the bio at its position, and the cover is only
 * uploaded when a file was chosen.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // the save() stubs aren't needed by every test
class AdminBookServiceImplUnitTest {

    @Mock
    private BookService bookService;

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private CloudinaryService cloudinaryService;

    @InjectMocks
    private AdminBookServiceImpl adminBookService;

    @BeforeEach
    void saveReturnsWhatItIsGiven() {
        when(authorRepository.save(any(Author.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(genreRepository.save(any(Genre.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createBook_copiesTheFormIntoTheSavedBook() throws IOException {
        final var book = adminBookService.createBook(form("Dan Brown", "Some Genre", "A bio."));

        verify(bookService).saveBook(book);
        assertThat(book.getBookTitle()).isEqualTo("Origin");
        assertThat(book.getDescription()).isEqualTo("<p>A description</p>"); // stored as paragraphs
        assertThat(book.getPages()).isEqualTo(480L);
        assertThat(book.getYear()).isEqualTo(2017);
        assertThat(book.getLanguage()).isEqualTo("English");
    }

    @Test
    void createBook_createsANewAuthorWithItsBio() throws IOException {
        final var book = adminBookService.createBook(form("Dan Brown", "Some Genre", "  Author of Origin. "));

        assertThat(book.getAuthorInBooks())
                .extracting(Author::getName, Author::getDescription)
                .containsExactly(tuple("Dan Brown", "Author of Origin.")); // trimmed
    }

    @Test
    void createBook_reusesAnExistingAuthor_andReplacesItsBio() throws IOException {
        final var existing = new Author();
        existing.setId(3L);
        existing.setName("Dan Brown");
        existing.setDescription("Old bio.");
        when(authorRepository.findByName("Dan Brown")).thenReturn(Optional.of(existing));

        final var book = adminBookService.createBook(form("Dan Brown", "Some Genre", "New bio."));

        assertThat(book.getAuthorInBooks()).containsExactly(existing);
        assertThat(existing.getDescription()).isEqualTo("New bio.");
        verify(authorRepository).save(existing); // saved, so the bio changes on all of their books
    }

    @Test
    void createBook_givesEachAuthorTheBioAtItsPosition() throws IOException {
        final var book = adminBookService.createBook(
                form("Dan Brown, Colleen Hoover", "Some Genre", "Bio of Dan.", "Bio of Colleen."));

        assertThat(book.getAuthorInBooks())
                .extracting(Author::getName, Author::getDescription)
                .containsExactlyInAnyOrder(tuple("Dan Brown", "Bio of Dan."), tuple("Colleen Hoover", "Bio of Colleen."));
    }

    @Test
    void createBook_reusesAnExistingGenre_andCreatesANewOne() throws IOException {
        final var history = new Genre();
        history.setId(1L);
        history.setType("History");
        when(genreRepository.findByType("History")).thenReturn(Optional.of(history));

        final var book = adminBookService.createBook(form("Dan Brown", "History, Brand New Genre", "A bio."));

        assertThat(book.getGenresInBooks()).extracting(Genre::getType)
                .containsExactlyInAnyOrder("History", "Brand New Genre");
        assertThat(book.getGenresInBooks()).contains(history);
        final var saved = forClass(Genre.class);
        verify(genreRepository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo("Brand New Genre");
    }

    @Test
    void createBook_uploadsTheCover_andStoresItsUrl() throws IOException {
        final var form = form("Dan Brown", "Some Genre", "A bio.");
        form.setCoverImage(new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "bytes".getBytes()));
        when(cloudinaryService.uploadImage(form.getCoverImage())).thenReturn("https://res.cloudinary.com/demo/cover.jpg");

        final var book = adminBookService.createBook(form);

        assertThat(book.getImageUrl()).isEqualTo("https://res.cloudinary.com/demo/cover.jpg");
    }

    @Test
    void updateBook_withoutANewCover_doesNotUpload_soTheCurrentCoverIsKept() throws IOException {
        final var form = form("Dan Brown", "Some Genre", "A bio.");
        form.setId(42L);
        form.setCoverImage(new MockMultipartFile("coverImage", "", "application/octet-stream", new byte[0])); // nothing chosen
        when(bookService.updateBook(any(Book.class), eq(42L))).thenAnswer(invocation -> invocation.getArgument(0));

        final var book = adminBookService.updateBook(42L, form);

        verify(cloudinaryService, never()).uploadImage(any());
        assertThat(book.getImageUrl()).isNull(); // BookService.updateBook keeps the current cover for null
        verify(bookService).updateBook(book, 42L);
    }

    @Test
    void createBook_doesNotTouchTheDatabase_whenTheUploadFails() throws IOException {
        final var form = form("Dan Brown", "Some Genre", "A bio.");
        form.setCoverImage(new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "bytes".getBytes()));
        when(cloudinaryService.uploadImage(any())).thenThrow(new IOException("cloudinary unavailable"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> adminBookService.createBook(form))
                .isInstanceOf(IOException.class);

        verify(authorRepository, never()).save(any(Author.class));
        verify(genreRepository, never()).save(any(Genre.class));
        verify(bookService, never()).saveBook(any(Book.class));
    }

    private static BookForm form(String authorNames, String genreNames, String... bios) {
        final var form = new BookForm();
        form.setBookTitle("Origin");
        form.setDescription("A description");
        form.setPages(480L);
        form.setYear(2017);
        form.setLanguage("English");
        form.setAuthorNames(authorNames);
        form.setGenreNames(genreNames);
        form.setAuthorBios(new ArrayList<>(List.of(bios)));
        return form;
    }
}
