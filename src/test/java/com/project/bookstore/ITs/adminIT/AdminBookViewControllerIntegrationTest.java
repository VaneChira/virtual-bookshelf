package com.project.bookstore.ITs.adminIT;

import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import com.project.bookstore.controller.view.AdminBookViewController;
import com.project.bookstore.controller.advice.GlobalModelAttributes;
import com.project.bookstore.security.PasswordEncoderConfiguration;
import com.project.bookstore.security.SecurityConfiguration;
import com.project.bookstore.security.UserSecurityService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.CloudinaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Web-layer test for AdminBookViewController's POST routes: authorization enforcement
 * (the same /admin/** matcher + real filter chain approach as
 * BookRestControllerAuthorizationIntegrationTest), the authorNames/genreNames
 * find-or-create-by-name resolution logic, the required author bios, and the two author lookups
 * the form's scripts use (bio autofill and name suggestions), with BookService mocked.
 */
@WebMvcTest(controllers = AdminBookViewController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = GlobalModelAttributes.class))
@Import({PasswordEncoderConfiguration.class, SecurityConfiguration.class})
class AdminBookViewControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private AuthorRepository authorRepository;

    @MockitoBean
    private GenreRepository genreRepository;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    // Security collaborators: the app's UserDetailsService (Spring Security builds the login from it)
    // and the success handler SecurityConfiguration takes as a constructor arg.
    @MockitoBean
    private UserSecurityService userSecurityService;

    @MockitoBean
    private AuthenticationSuccessHandler authenticationSuccessHandler;

    // Authors are saved (new ones, and existing ones to store their bio); a bare mock would return null,
    // which would end up in the book's author set.
    @BeforeEach
    void authorSaveReturnsTheAuthor() {
        when(authorRepository.save(any(Author.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void dashboard_returns403_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboard_redirectsToLogin_whenAnonymous() throws Exception {
        // Unauthenticated (vs. authenticated-but-wrong-role above) hits formLogin()'s
        // entry point, which redirects to the login page rather than a 403.
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void dashboard_showsPaginatedBooksAndStats_whenUserIsAdmin() throws Exception {
        final var book = new Book();
        book.setId(1L);
        book.setBookTitle("Some Book");
        final Page<Book> page = new PageImpl<>(List.of(book), PageRequest.of(0, 10), 1);
        when(bookService.findAll(any(Pageable.class))).thenReturn(page);
        when(authorRepository.count()).thenReturn(5L);
        when(genreRepository.count()).thenReturn(3L);

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attribute("totalBooks", 1L))
                .andExpect(model().attribute("totalAuthors", 5L))
                .andExpect(model().attribute("totalGenres", 3L));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void dashboard_sortsByNewestFirst_byDefault() throws Exception {
        final Page<Book> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(bookService.findAll(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sort", "newest"));

        final var captor = forClass(Pageable.class);
        verify(bookService).findAll(captor.capture());
        final var order = captor.getValue().getSort().getOrderFor("id");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void dashboard_sortsByOldestFirst_whenSortParamIsOldest() throws Exception {
        final Page<Book> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(bookService.findAll(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/admin").param("sort", "oldest"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sort", "oldest"));

        final var captor = forClass(Pageable.class);
        verify(bookService).findAll(captor.capture());
        final var order = captor.getValue().getSort().getOrderFor("id");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void createBook_returns403_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(post("/admin/books")
                        .with(csrf())
                        .param("bookTitle", "Some Book"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_reusesExistingAuthorAndGenre_whenNameAlreadyExists() throws Exception {
        final var author = new Author();
        author.setId(3L);
        author.setName("Dan Brown");
        final var genre = new Genre();
        genre.setId(7L);
        genre.setType("Mystery");
        when(authorRepository.findByName("Dan Brown")).thenReturn(author);
        when(genreRepository.findByType("Mystery")).thenReturn(genre);

        final var coverImage = new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        mockMvc.perform(multipart("/admin/books")
                        .file(coverImage)
                        .with(csrf())
                        .param("bookTitle", "Some Book")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Dan Brown")
                        .param("authorBios", "Author of Origin.")
                        .param("genreNames", "Mystery"))
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(Book.class);
        verify(bookService).saveBook(captor.capture());
        final var savedBook = captor.getValue();
        assertThat(savedBook.getBookTitle()).isEqualTo("Some Book");
        assertThat(savedBook.getDescription()).isEqualTo("A description");
        assertThat(savedBook.getAuthorInBooks()).containsExactly(author);
        assertThat(savedBook.getGenresInBooks()).containsExactly(genre);
        // the existing author is reused, but saved again to store the submitted bio
        verify(authorRepository).save(author);
        assertThat(author.getDescription()).isEqualTo("Author of Origin.");
        verify(genreRepository, never()).save(any(Genre.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_createsNewAuthorAndGenre_whenNameDoesNotExistYet() throws Exception {
        when(authorRepository.findByName("New Author")).thenReturn(null);
        when(genreRepository.findByType("New Genre")).thenReturn(null);
        when(genreRepository.save(any(Genre.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var coverImage = new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        mockMvc.perform(multipart("/admin/books")
                        .file(coverImage)
                        .with(csrf())
                        .param("bookTitle", "Some Book")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "New Author")
                        .param("authorBios", "A new author's bio.")
                        .param("genreNames", "New Genre"))
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(Book.class);
        verify(bookService).saveBook(captor.capture());
        assertThat(captor.getValue().getAuthorInBooks())
                .extracting(Author::getName, Author::getDescription)
                .containsExactly(tuple("New Author", "A new author's bio."));
        assertThat(captor.getValue().getGenresInBooks())
                .extracting(Genre::getType).containsExactly("New Genre");
        verify(authorRepository).save(any(Author.class));
        verify(genreRepository).save(any(Genre.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenAuthorAndGenreAreMissing() throws Exception {
        mockMvc.perform(post("/admin/books")
                        .with(csrf())
                        .param("bookTitle", "No Relations Book")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorInBooks"))
                .andExpect(model().attributeHasFieldErrors("book", "genresInBooks"));

        verify(bookService, never()).saveBook(any(Book.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenCoverImageIsMissing() throws Exception {
        mockMvc.perform(post("/admin/books")
                        .with(csrf())
                        .param("bookTitle", "No Cover Book")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Some Author")
                        .param("authorBios", "Some bio.")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "imageUrl"));

        verify(bookService, never()).saveBook(any(Book.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_addsSuccessFlashMessage_withBookTitle() throws Exception {
        final var coverImage = new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        mockMvc.perform(multipart("/admin/books")
                        .file(coverImage)
                        .with(csrf())
                        .param("bookTitle", "Some Book")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Some Author")
                        .param("authorBios", "Some bio.")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("successMessage", "\"Some Book\" was added successfully."));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/admin/books")
                        .with(csrf())
                        .param("bookTitle", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "bookTitle"));

        verify(bookService, never()).saveBook(any(Book.class));
    }

    /**
     * Regression test: author/genre resolution used to run before the hasErrors()
     * check, so a brand-new author/genre name got persisted even when the overall
     * submission failed validation for an unrelated reason (e.g. a blank title) -
     * leaving orphaned rows behind for a book that was never actually saved.
     */
    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_doesNotCreateNewAuthorOrGenre_whenSubmissionFailsValidation() throws Exception {
        mockMvc.perform(post("/admin/books")
                        .with(csrf())
                        .param("bookTitle", "")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Brand New Author")
                        .param("authorBios", "Some bio.")
                        .param("genreNames", "Brand New Genre"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"));

        verify(authorRepository, never()).save(any(Author.class));
        verify(genreRepository, never()).save(any(Genre.class));
        verify(bookService, never()).saveBook(any(Book.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_delegatesToServiceWithResolvedRelations() throws Exception {
        final var author = new Author();
        author.setId(5L);
        author.setName("Veronica Roth");
        when(authorRepository.findByName("Veronica Roth")).thenReturn(author);

        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("bookTitle", "Updated Title")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Veronica Roth")
                        .param("authorBios", "Author of Divergent.")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(Book.class);
        verify(bookService).updateBook(captor.capture(), eq(42L));
        assertThat(captor.getValue().getBookTitle()).isEqualTo("Updated Title");
        assertThat(captor.getValue().getAuthorInBooks()).containsExactly(author);
        assertThat(author.getDescription()).isEqualTo("Author of Divergent.");
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_addsSuccessFlashMessage_withBookTitle() throws Exception {
        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("bookTitle", "Updated Title")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Some Author")
                        .param("authorBios", "Some bio.")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("successMessage", "\"Updated Title\" was updated successfully."));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_redisplaysFormWithError_whenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("bookTitle", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "bookTitle"));

        verify(bookService, never()).updateBook(any(Book.class), eq(42L));
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void deleteBook_returns403_whenUserIsNotAdmin() throws Exception {
        doNothing().when(bookService).deleteBookById(anyLong());

        mockMvc.perform(post("/admin/books/42/delete").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void deleteBook_delegatesToService_whenUserIsAdmin() throws Exception {
        doNothing().when(bookService).deleteBookById(42L);

        mockMvc.perform(post("/admin/books/42/delete").with(csrf()))
                .andExpect(status().is3xxRedirection());

        verify(bookService).deleteBookById(42L);
    }

    // --- Author bios: required, one per author name, saved onto the author (new or existing) ---

    /** A create-book form that is valid except for whatever authorNames/authorBios make it. */
    private ResultActions postNewBook(String authorNames, String... authorBios)
            throws Exception {
        final var coverImage = new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        final var request = multipart("/admin/books")
                .file(coverImage)
                .with(csrf())
                .param("bookTitle", "Some Book")
                .param("description", "A description")
                .param("pages", "300")
                .param("year", "2020")
                .param("language", "English")
                .param("authorNames", authorNames)
                .param("genreNames", "Some Genre");
        if (authorBios.length > 0) {
            request.param("authorBios", authorBios);
        }
        return mockMvc.perform(request);
    }

    private void assertFormRedisplayedWithAuthorErrorAndNothingSaved(ResultActions result)
            throws Exception {
        result.andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorInBooks"));
        verify(authorRepository, never()).save(any(Author.class));
        verify(bookService, never()).saveBook(any(Book.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_givesEachAuthorTheBioAtTheSamePosition() throws Exception {
        postNewBook("Author One, Author Two", "Bio one.", "Bio two.")
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(Book.class);
        verify(bookService).saveBook(captor.capture());
        assertThat(captor.getValue().getAuthorInBooks())
                .extracting(Author::getName, Author::getDescription)
                .containsExactlyInAnyOrder(tuple("Author One", "Bio one."), tuple("Author Two", "Bio two."));
    }

    /**
     * With @RequestParam List<String>, Spring would split a single submitted bio on its commas;
     * the controller reads the raw values instead, so this stays one bio.
     */
    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_keepsABioWithCommasAsOneBio() throws Exception {
        postNewBook("Dan Brown", "Born in Exeter, New Hampshire, he writes thrillers.")
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(Author.class);
        verify(authorRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isEqualTo("Born in Exeter, New Hampshire, he writes thrillers.");
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_trimsTheBio() throws Exception {
        postNewBook("Dan Brown", "   Author of Origin.  ")
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(Author.class);
        verify(authorRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isEqualTo("Author of Origin.");
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_replacesTheBioOfAnExistingAuthor() throws Exception {
        final var author = new Author();
        author.setId(3L);
        author.setName("Dan Brown");
        author.setDescription("Old bio.");
        when(authorRepository.findByName("Dan Brown")).thenReturn(author);

        postNewBook("Dan Brown", "New bio.")
                .andExpect(status().is3xxRedirection());

        verify(authorRepository).save(author);
        assertThat(author.getDescription()).isEqualTo("New bio.");
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenTheBioIsMissing() throws Exception {
        assertFormRedisplayedWithAuthorErrorAndNothingSaved(postNewBook("Dan Brown"));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenTheBioIsBlank() throws Exception {
        assertFormRedisplayedWithAuthorErrorAndNothingSaved(postNewBook("Dan Brown", "   "));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenThereAreFewerBiosThanAuthors() throws Exception {
        assertFormRedisplayedWithAuthorErrorAndNothingSaved(postNewBook("Author One, Author Two", "Bio one."));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenABioIsLongerThanTheColumnAllows() throws Exception {
        assertFormRedisplayedWithAuthorErrorAndNothingSaved(postNewBook("Dan Brown", "x".repeat(1001)));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_acceptsABioOfExactlyTheMaximumLength() throws Exception {
        postNewBook("Dan Brown", "x".repeat(1000))
                .andExpect(status().is3xxRedirection());

        verify(bookService).saveBook(any(Book.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_redisplaysFormWithError_whenTheBioIsMissing() throws Exception {
        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("bookTitle", "Updated Title")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Veronica Roth")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorInBooks"));

        verify(authorRepository, never()).save(any(Author.class));
        verify(bookService, never()).updateBook(any(Book.class), eq(42L));
    }

    // --- GET /admin/authors/bio: fills in an existing author's bio on the form ---

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorBio_returnsTheBioAsPlainText_whenTheAuthorExists() throws Exception {
        final var author = new Author();
        author.setName("Dan Brown");
        author.setDescription("Author of Origin.");
        when(authorRepository.findByName("Dan Brown")).thenReturn(author);

        mockMvc.perform(get("/admin/authors/bio").param("name", "  Dan Brown "))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("Author of Origin."));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorBio_returnsAnEmptyPlainTextBody_whenTheAuthorHasNoBio() throws Exception {
        final var author = new Author();
        author.setName("Dan Brown");
        when(authorRepository.findByName("Dan Brown")).thenReturn(author);

        mockMvc.perform(get("/admin/authors/bio").param("name", "Dan Brown"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(""));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorBio_returns404_whenNoAuthorHasThatName() throws Exception {
        when(authorRepository.findByName("Nobody")).thenReturn(null);

        mockMvc.perform(get("/admin/authors/bio").param("name", "Nobody"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void authorBio_returns403_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(get("/admin/authors/bio").param("name", "Dan Brown"))
                .andExpect(status().isForbidden());
    }

    // --- GET /admin/authors/suggestions: existing author names while typing ---

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorSuggestions_returnsTheMatchingNamesAsJson() throws Exception {
        final var author = new Author();
        author.setName("Colleen Hoover");
        when(authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc("Colle")).thenReturn(List.of(author));

        mockMvc.perform(get("/admin/authors/suggestions").param("q", " Colle "))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value("Colleen Hoover"));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorSuggestions_returnsNothing_forFewerThanTwoCharacters() throws Exception {
        mockMvc.perform(get("/admin/authors/suggestions").param("q", " C "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(authorRepository, never()).findTop8ByNameContainingIgnoreCaseOrderByNameAsc(any());
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void authorSuggestions_returns403_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(get("/admin/authors/suggestions").param("q", "Colle"))
                .andExpect(status().isForbidden());
    }
}
