package com.project.bookstore.ITs.adminIT;

import com.project.bookstore.controller.advice.GlobalModelAttributes;
import com.project.bookstore.controller.rest.AdminAuthorRestController;
import com.project.bookstore.model.Author;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.security.PasswordEncoderConfiguration;
import com.project.bookstore.security.SecurityConfiguration;
import com.project.bookstore.security.UserSecurityService;
import com.project.bookstore.service.AuthorServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.Optional;

/**
 * Web-layer test for AdminAuthorRestController, the author lookups behind the admin book form's
 * scripts (bio autofill and name suggestions). The real AuthorServiceImpl runs against a mocked
 * AuthorRepository. The real
 * SecurityConfiguration filter chain is loaded, so the /admin/** admin-only rule applies.
 */
@WebMvcTest(controllers = AdminAuthorRestController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = GlobalModelAttributes.class))
@Import({AuthorServiceImpl.class, PasswordEncoderConfiguration.class, SecurityConfiguration.class})
class AdminAuthorRestControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthorRepository authorRepository;

    // Security collaborators: the app's UserDetailsService (Spring Security builds the login from it)
    // and the success handler SecurityConfiguration takes as a constructor arg.
    @MockitoBean
    private UserSecurityService userSecurityService;

    @MockitoBean
    private AuthenticationSuccessHandler authenticationSuccessHandler;

    // --- GET /admin/authors/bio: fills in an existing author's bio on the form ---

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorBio_returnsTheBioAsPlainText_whenTheAuthorExists() throws Exception {
        final var author = new Author();
        author.setName("Dan Brown");
        author.setDescription("Author of Origin.");
        when(authorRepository.findByName("Dan Brown")).thenReturn(Optional.of(author));

        // the name is normalized like on save: trimmed, double spaces collapsed
        mockMvc.perform(get("/admin/authors/bio").param("name", "  Dan   Brown "))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string("Author of Origin."));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorBio_returnsAnEmptyPlainTextBody_whenTheAuthorHasNoBio() throws Exception {
        final var author = new Author();
        author.setName("Dan Brown");
        when(authorRepository.findByName("Dan Brown")).thenReturn(Optional.of(author));

        mockMvc.perform(get("/admin/authors/bio").param("name", "Dan Brown"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(""));
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void authorBio_returns404_whenNoAuthorHasThatName() throws Exception {
        when(authorRepository.findByName("Nobody")).thenReturn(Optional.empty());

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

    @Test
    void authorBio_redirectsToLogin_whenAnonymous() throws Exception {
        mockMvc.perform(get("/admin/authors/bio").param("name", "Dan Brown"))
                .andExpect(status().is3xxRedirection());
    }
}
