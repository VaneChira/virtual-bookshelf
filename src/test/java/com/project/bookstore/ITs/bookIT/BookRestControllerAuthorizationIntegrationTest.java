package com.project.bookstore.ITs.bookIT;

import com.project.bookstore.controller.rest.BookRestController;
import com.project.bookstore.controller.advice.GlobalModelAttributes;
import com.project.bookstore.security.PasswordEncoderConfiguration;
import com.project.bookstore.security.SecurityConfiguration;
import com.project.bookstore.security.UserSecurityService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.CloudinaryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the @PreAuthorize("hasRole('ADMIN')") annotations on BookRestController's
 * mutating endpoints are actually enforced end-to-end. Unlike
 * CloudinaryControllerIntegrationTest, this leaves the real security filter chain
 * enabled (no addFilters = false) — AccessDeniedException from a failed @PreAuthorize
 * check only gets translated into a proper 403 response by ExceptionTranslationFilter,
 * which is part of that chain, so a non-admin case needs it running to observe a clean
 * 403 rather than an unhandled exception. Mutating requests need a CSRF token as a
 * result, supplied via the csrf() request post-processor.
 */
@WebMvcTest(controllers = BookRestController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = GlobalModelAttributes.class))
// SecurityConfiguration must be imported explicitly: @WebMvcTest only picks up security classes
// that extend WebSecurityConfigurerAdapter (gone since Spring Boot 3). Without it the slice falls
// back to Boot's default security, where any logged-in user may do anything.
@Import({PasswordEncoderConfiguration.class, SecurityConfiguration.class})
class BookRestControllerAuthorizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    // Security collaborators: the app's UserDetailsService (Spring Security builds the login from it)
    // and the success handler SecurityConfiguration takes as a constructor arg.
    @MockitoBean
    private UserSecurityService userSecurityService;

    @MockitoBean
    private AuthenticationSuccessHandler authenticationSuccessHandler;

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void addBook_returns403_whenUserIsNotAdmin() throws Exception {
        mockMvc.perform(post("/api/books/addBook")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookTitle\":\"Some Book\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "ROLE_ADMIN")
    void addBook_succeeds_whenUserIsAdmin() throws Exception {
        mockMvc.perform(post("/api/books/addBook")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookTitle\":\"Some Book\",\"description\":\"A test description.\"," +
                                "\"pages\":200,\"year\":2020,\"language\":\"English\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "ROLE_USER")
    void deleteBookById_returns403_whenUserIsNotAdmin() throws Exception {
        doNothing().when(bookService).deleteBookById(anyLong());

        mockMvc.perform(delete("/api/books/deleteBookById/1").with(csrf()))
                .andExpect(status().isForbidden());
    }
}
