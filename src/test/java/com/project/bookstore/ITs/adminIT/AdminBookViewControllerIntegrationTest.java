package com.project.bookstore.ITs.adminIT;

import com.project.bookstore.controller.advice.GlobalModelAttributes;
import com.project.bookstore.controller.view.AdminBookViewController;
import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import com.project.bookstore.security.PasswordEncoderConfiguration;
import com.project.bookstore.security.SecurityConfiguration;
import com.project.bookstore.security.UserSecurityService;
import com.project.bookstore.service.AdminBookService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.validation.BookFormValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Web-layer test for AdminBookViewController: the real SecurityConfiguration filter chain (so the
 * /admin/** admin-only rule applies), binding of the submitted form into a BookForm, the real
 * validation (BookForm's annotations + BookFormValidator), rendering of the add/edit form, and the
 * redirects/messages. Saving is AdminBookService's job and is mocked here (see AdminBookServiceImplUnitTest);
 * the author lookups the form's scripts call are tested in AdminAuthorRestControllerIntegrationTest.
 */
@WebMvcTest(controllers = AdminBookViewController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = GlobalModelAttributes.class))
@Import({PasswordEncoderConfiguration.class, SecurityConfiguration.class, BookFormValidator.class})
class AdminBookViewControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private AdminBookService adminBookService;

    // only for the dashboard's author/genre counts
    @MockitoBean
    private AuthorRepository authorRepository;

    @MockitoBean
    private GenreRepository genreRepository;

    // Security collaborators: the app's UserDetailsService (Spring Security builds the login from it)
    // and the success handler SecurityConfiguration takes as a constructor arg.
    @MockitoBean
    private UserSecurityService userSecurityService;

    @MockitoBean
    private AuthenticationSuccessHandler authenticationSuccessHandler;

    // --- dashboard ---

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

    // --- add / edit form pages ---

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void newBookForm_showsAnEmptyForm() throws Exception {
        mockMvc.perform(get("/admin/books/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attribute("book", instanceOf(BookForm.class)))
                .andExpect(content().string(containsString("Add Book")));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void editBookForm_showsTheBookWithEachAuthorsBioInItsOwnBox() throws Exception {
        final var author = new Author();
        author.setName("Dan Brown");
        author.setDescription("Author of Origin.");
        final var book = new Book();
        book.setId(42L);
        book.setBookTitle("Origin");
        book.setAuthorInBooks(Set.of(author));
        when(bookService.findBookById(42L)).thenReturn(book);

        mockMvc.perform(get("/admin/books/42/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(content().string(containsString("value=\"Dan Brown\"")))
                .andExpect(content().string(containsString("name=\"authorBios[0]\"")))
                .andExpect(content().string(containsString("Author of Origin.")))
                // the id is sent back, so the validator knows it's an edit
                .andExpect(content().string(containsString("name=\"id\" value=\"42\"")));
    }

    // --- create ---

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
    void createBook_passesTheSubmittedFormToTheService_andRedirectsWithAMessage() throws Exception {
        when(adminBookService.createBook(any(BookForm.class))).thenReturn(bookTitled("Some Book"));

        newBookRequest("Dan Brown, Colleen Hoover", "Bio one.", "Bio two.")
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "\"Some Book\" was added successfully."));

        final var captor = forClass(BookForm.class);
        verify(adminBookService).createBook(captor.capture());
        final var form = captor.getValue();
        assertThat(form.getBookTitle()).isEqualTo("Some Book");
        assertThat(form.getPages()).isEqualTo(300L);
        assertThat(form.getYear()).isEqualTo(2020);
        assertThat(form.authorNameList()).containsExactly("Dan Brown", "Colleen Hoover");
        assertThat(form.getAuthorBios()).containsExactly("Bio one.", "Bio two.");
        assertThat(form.genreNameList()).containsExactly("Some Genre");
        assertThat(form.getCoverImage().getOriginalFilename()).isEqualTo("cover.jpg");
    }

    /** authorBios[0] is bound as one value; a plain "authorBios" list would be split on the commas. */
    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_keepsABioWithCommasAsOneBio() throws Exception {
        when(adminBookService.createBook(any(BookForm.class))).thenReturn(bookTitled("Some Book"));

        newBookRequest("Dan Brown", "Born in Exeter, New Hampshire, he writes thrillers.")
                .andExpect(status().is3xxRedirection());

        final var captor = forClass(BookForm.class);
        verify(adminBookService).createBook(captor.capture());
        assertThat(captor.getValue().getAuthorBios())
                .containsExactly("Born in Exeter, New Hampshire, he writes thrillers.");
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

        verifyNoInteractions(adminBookService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenAuthorAndGenreAreMissing() throws Exception {
        final var coverImage = new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        mockMvc.perform(multipart("/admin/books")
                        .file(coverImage)
                        .with(csrf())
                        .param("bookTitle", "No Relations Book")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorNames", "genreNames"))
                // no authors means no bios to check: only the two "required" errors, not a bio error too
                .andExpect(model().attributeErrorCount("book", 2));

        verifyNoInteractions(adminBookService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenCoverImageIsMissing() throws Exception {
        final var request = multipart("/admin/books").with(csrf());
        validFields(request, "Dan Brown", "A bio.");

        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "coverImage"));

        verifyNoInteractions(adminBookService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenABioIsMissing() throws Exception {
        newBookRequest("Dan Brown, Colleen Hoover", "Only one bio.")
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorBios"))
                .andExpect(content().string(containsString("Every author needs a bio")));

        verifyNoInteractions(adminBookService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_showsTheErrorUnderTheBlankBio_andKeepsWhatWasTyped() throws Exception {
        newBookRequest("Dan Brown, Colleen Hoover", "Bio of Dan.", "   ")
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorBios[1]"))
                .andExpect(content().string(containsString("A bio for Colleen Hoover is required")))
                // the typed names and the other bio come back, so nothing has to be typed again
                .andExpect(content().string(containsString("value=\"Dan Brown, Colleen Hoover\"")))
                .andExpect(content().string(containsString("Bio of Dan.")));

        verifyNoInteractions(adminBookService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_redisplaysFormWithError_whenABioIsLongerThan1000Characters() throws Exception {
        newBookRequest("Dan Brown", "x".repeat(1001))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("book", "authorBios[0]"));

        verifyNoInteractions(adminBookService);
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void createBook_acceptsABioOfExactly1000Characters() throws Exception {
        when(adminBookService.createBook(any(BookForm.class))).thenReturn(bookTitled("Some Book"));

        newBookRequest("Dan Brown", "x".repeat(1000))
                .andExpect(status().is3xxRedirection());

        verify(adminBookService).createBook(any(BookForm.class));
    }

    // --- update ---

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_passesTheIdAndFormToTheService_andRedirectsWithAMessage() throws Exception {
        when(adminBookService.updateBook(eq(42L), any(BookForm.class))).thenReturn(bookTitled("Updated Title"));

        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("id", "42")
                        .param("bookTitle", "Updated Title")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Veronica Roth")
                        .param("authorBios[0]", "Author of Divergent.")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("successMessage", "\"Updated Title\" was updated successfully."));

        final var captor = forClass(BookForm.class);
        verify(adminBookService).updateBook(eq(42L), captor.capture());
        assertThat(captor.getValue().getBookTitle()).isEqualTo("Updated Title");
        assertThat(captor.getValue().getAuthorBios()).containsExactly("Author of Divergent.");
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_redisplaysFormWithError_whenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("id", "42")
                        .param("bookTitle", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "bookTitle"));

        verify(adminBookService, never()).updateBook(anyLong(), any(BookForm.class));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void updateBook_redisplaysFormWithError_whenTheBioIsMissing() throws Exception {
        mockMvc.perform(post("/admin/books/42")
                        .with(csrf())
                        .param("id", "42")
                        .param("bookTitle", "Updated Title")
                        .param("description", "A description")
                        .param("pages", "300")
                        .param("year", "2020")
                        .param("language", "English")
                        .param("authorNames", "Veronica Roth")
                        .param("genreNames", "Some Genre"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/book-form"))
                .andExpect(model().attributeHasFieldErrors("book", "authorBios"));

        verify(adminBookService, never()).updateBook(anyLong(), any(BookForm.class));
    }

    // --- delete ---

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

    // --- helpers ---

    /** Posts an add-book form with a cover; valid except for whatever the authors/bios make it. */
    private ResultActions newBookRequest(String authorNames, String... authorBios) throws Exception {
        return mockMvc.perform(newBook(authorNames, authorBios));
    }

    private MockMultipartHttpServletRequestBuilder newBook(String authorNames, String... authorBios) {
        final var coverImage = new MockMultipartFile("coverImage", "cover.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        final var request = multipart("/admin/books").file(coverImage);
        request.with(csrf());
        validFields(request, authorNames, authorBios);
        return request;
    }

    private static void validFields(MockMultipartHttpServletRequestBuilder request, String authorNames, String... authorBios) {
        request.param("bookTitle", "Some Book")
                .param("description", "A description")
                .param("pages", "300")
                .param("year", "2020")
                .param("language", "English")
                .param("authorNames", authorNames)
                .param("genreNames", "Some Genre");
        for (int i = 0; i < authorBios.length; i++) {
            request.param("authorBios[" + i + "]", authorBios[i]);
        }
    }

    private static Book bookTitled(String title) {
        final var book = new Book();
        book.setBookTitle(title);
        return book;
    }
}
