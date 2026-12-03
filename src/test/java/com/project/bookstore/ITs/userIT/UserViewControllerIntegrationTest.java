package com.project.bookstore.ITs.userIT;

import com.project.bookstore.BaseTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /user/{id}, the profile page, through a real request: mainly the "has read most in"
 * genres box, which userprofile.html renders from the GenreCount rows (type and booksRead).
 * <p>
 * The seeded user anne@example.com (id 2) has read one book, Origin, whose genre is Fiction.
 * Request logging is off for the same reason as in HomeViewControllerIntegrationTest:
 * Book.toString() reads a lazy collection after the session has closed.
 */
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
public class UserViewControllerIntegrationTest extends BaseTest {

    private static final String READER_EMAIL = "anne@example.com";
    private static final Long READER_ID = 2L;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_userHasReadABook_then_profileListsItsGenreWithTheCount() throws Exception {
        final var html = mockMvc.perform(get("/user/" + READER_ID))
                .andExpect(status().isOk())
                .andExpect(model().attribute("mostReadGenres", contains(hasProperty("type", is("Fiction")))))
                .andReturn().getResponse().getContentAsString();

        // <h5 ...>1</h5> then <span class="text-muted">Fiction</span>
        final var genreBox = Pattern.compile("<h5[^>]*>1</h5>\\s*<span class=\"text-muted\">Fiction</span>");
        assertThat(genreBox.matcher(html).find()).as("genre box shows 'Fiction' with 1 book").isTrue();
    }

    @Test
    @WithMockUser(username = READER_EMAIL)
    void when_userDoesNotExist_then_profileRedirectsHome() throws Exception {
        mockMvc.perform(get("/user/999999"))
                .andExpect(redirectedUrl("/"));
    }
}
