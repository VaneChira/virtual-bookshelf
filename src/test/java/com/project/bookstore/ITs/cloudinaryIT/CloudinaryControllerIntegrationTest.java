package com.project.bookstore.ITs.cloudinaryIT;

import com.project.bookstore.controller.rest.BookRestController;
import com.project.bookstore.controller.advice.GlobalModelAttributes;
import com.project.bookstore.security.PasswordEncoderConfiguration;
import com.project.bookstore.security.SecurityConfiguration;
import com.project.bookstore.security.UserSecurityService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.CloudinaryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer integration test for {@code POST /api/books/upload-cover}: a real
 * {@link MockMvc} pipeline (multipart parsing, argument resolution, status mapping,
 * response writing) driving {@link BookRestController}, with the service collaborators
 * mocked. Security filters are disabled so the test focuses on the endpoint itself.
 */
@WebMvcTest(controllers = BookRestController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = GlobalModelAttributes.class))
@AutoConfigureMockMvc(addFilters = false)
// SecurityConfiguration must be imported explicitly since Spring Boot 3 (@WebMvcTest only picked it up
// while it extended WebSecurityConfigurerAdapter); it brings @EnableMethodSecurity, which enforces the
// @PreAuthorize below. PasswordEncoderConfiguration supplies the encoder Spring Security's login uses.
@Import({PasswordEncoderConfiguration.class, SecurityConfiguration.class})
// upload-cover is now @PreAuthorize("hasRole('ADMIN')"); that's enforced by a method
// interceptor independent of the (disabled) filter chain, so it still needs a principal.
@WithMockUser(authorities = "ROLE_ADMIN")
class CloudinaryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    @MockitoBean
    private BookService bookService;

    // The app's UserDetailsService; Spring Security's login is built from it (mocked: no DB in this slice).
    @MockitoBean
    private UserSecurityService userSecurityService;

    // SecurityConfiguration takes this as a constructor arg;
    // filters are disabled here so it's never actually invoked.
    @MockitoBean
    private AuthenticationSuccessHandler authenticationSuccessHandler;

    @Test
    void uploadCover_returns200AndTheSecureUrl() throws Exception {
        when(cloudinaryService.uploadImage(any()))
                .thenReturn("https://res.cloudinary.com/demo/image/upload/v1/book_covers/cover.jpg");

        final var file = new MockMultipartFile(
                "file", "cover.jpg", MediaType.IMAGE_JPEG_VALUE, "fake-image-bytes".getBytes());

        mockMvc.perform(multipart("/api/books/upload-cover").file(file))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "https://res.cloudinary.com/demo/image/upload/v1/book_covers/cover.jpg"));
    }

    @Test
    void uploadCover_returns500AndMessage_whenServiceFails() throws Exception {
        when(cloudinaryService.uploadImage(any())).thenThrow(new IOException("cloudinary unavailable"));

        final var file = new MockMultipartFile(
                "file", "cover.jpg", MediaType.IMAGE_JPEG_VALUE, "fake-image-bytes".getBytes());

        mockMvc.perform(multipart("/api/books/upload-cover").file(file))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Failed to upload image."));
    }

    @Test
    void uploadCover_returns400_whenFilePartIsMissing() throws Exception {
        mockMvc.perform(multipart("/api/books/upload-cover"))
                .andExpect(status().isBadRequest());
    }
}
