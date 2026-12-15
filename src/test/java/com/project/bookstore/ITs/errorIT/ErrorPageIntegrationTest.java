package com.project.bookstore.ITs.errorIT;

import com.project.bookstore.BaseTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * The app's own exceptions reach the reader with their status and message through
 * GlobalExceptionHandler, rendered on templates/error.html with the usual header data.
 * Logs in as the seeded generic reader (anne@example.com).
 */
@AutoConfigureMockMvc
class ErrorPageIntegrationTest extends BaseTest {

    private static final String READER_EMAIL = "anne@example.com";
    private static final long MISSING_BOOK_ID = 999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = READER_EMAIL)
    void aBookThatDoesNotExist_showsTheErrorPage_with404() throws Exception {
        mockMvc.perform(get("/bookdetails/" + MISSING_BOOK_ID))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("message", "Book " + MISSING_BOOK_ID + " was not found."))
                // the header still knows who is logged in
                .andExpect(model().attributeExists("currentUserName", "usedGenres"))
                .andExpect(content().string(containsString("Book " + MISSING_BOOK_ID + " was not found.")));
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void aPageOutsideTheBook_isStillAnsweredAsPlainTextForTheForm_with400() throws Exception {
        mockMvc.perform(post("/bookdetails/update-pages").with(csrf())
                        .param("bookId", "3")
                        .param("progressPage", "100000"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(containsString("Enter a page between 0 and")));
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void reviewingABookThatDoesNotExist_isA404() throws Exception {
        mockMvc.perform(post("/bookdetails/addreview").with(csrf())
                        .param("bookId", String.valueOf(MISSING_BOOK_ID))
                        .param("rating", "4"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }
}
