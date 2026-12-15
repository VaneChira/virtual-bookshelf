package com.project.bookstore.ITs.feedbackIT;

import com.project.bookstore.BaseTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Replying to reviews through the book page's endpoints (ReviewReplyController), against the real
 * database. Throwaway readers (ids from {@link #FIRST_TEST_USER_ID} up): {@link #REVIEWER_EMAIL}
 * reviewed book 2; {@link #REPLIER_EMAIL} and {@link #BYSTANDER_EMAIL} reply or try to. All their
 * rows are deleted by {@link #removeTestRows()}.
 */
@AutoConfigureMockMvc
class ReviewReplyControllerIntegrationTest extends BaseTest {

    private static final long BOOK_ID = 2;
    private static final long FIRST_TEST_USER_ID = 9301;
    private static final long REVIEWER_ID = 9301;
    private static final long REPLIER_ID = 9302;
    private static final long BYSTANDER_ID = 9303;
    private static final String REVIEWER_EMAIL = "reply.reviewer@example.test";
    private static final String REPLIER_EMAIL = "reply.replier@example.test";
    private static final String BYSTANDER_EMAIL = "reply.bystander@example.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void addTestRows() {
        addUser(REVIEWER_ID, "Rita", REVIEWER_EMAIL);
        addUser(REPLIER_ID, "Paul", REPLIER_EMAIL);
        addUser(BYSTANDER_ID, "Bea", BYSTANDER_EMAIL);
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, 1), (?, 1), (?, 1)",
                REVIEWER_ID, REPLIER_ID, BYSTANDER_ID);
        jdbcTemplate.update("INSERT INTO feedback (user_id, book_id, rating, comment, date) VALUES (?, ?, 4, ?, ?)",
                REVIEWER_ID, BOOK_ID, "Rita's review", "2024-04-01");
    }

    @AfterEach
    void removeTestRows() {
        jdbcTemplate.update("DELETE FROM review_reply WHERE user_id >= ? OR review_user_id >= ?",
                FIRST_TEST_USER_ID, FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM feedback WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id >= ?", FIRST_TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user WHERE id >= ?", FIRST_TEST_USER_ID);
    }

    // --- posting

    @Test
    @WithMockUser(username = REPLIER_EMAIL)
    void postingAReply_savesIt_andAnswersWithTheReviewsRepliesOpen() throws Exception {
        mockMvc.perform(post("/bookdetails/replies").with(csrf())
                        .param("reviewerId", String.valueOf(REVIEWER_ID))
                        .param("bookId", String.valueOf(BOOK_ID))
                        .param("text", "  I loved it too!  "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("I loved it too!")))
                .andExpect(content().string(containsString("vb-replies open")))
                .andExpect(content().string(containsString("Hide replies")));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT text FROM review_reply WHERE user_id = ? AND review_user_id = ? AND review_book_id = ?",
                String.class, REPLIER_ID, REVIEWER_ID, BOOK_ID)).isEqualTo("I loved it too!");
    }

    @Test
    @WithMockUser(username = REPLIER_EMAIL)
    void postingAnEmptyReply_isRefused_withTheReasonAsText() throws Exception {
        mockMvc.perform(post("/bookdetails/replies").with(csrf())
                        .param("reviewerId", String.valueOf(REVIEWER_ID))
                        .param("bookId", String.valueOf(BOOK_ID))
                        .param("text", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(containsString("Write something")));

        assertThat(replyCount()).isZero();
    }

    // --- editing

    @Test
    @WithMockUser(username = REPLIER_EMAIL)
    void editingOwnReply_withinFifteenMinutes_changesItAndMarksItEdited() throws Exception {
        final var replyId = addReply(REPLIER_ID, "Typo here", LocalDateTime.now().minusMinutes(5));

        mockMvc.perform(post("/bookdetails/replies/" + replyId + "/edit").with(csrf()).param("text", "No typo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No typo")))
                .andExpect(content().string(containsString("(edited)")));
    }

    @Test
    @WithMockUser(username = REPLIER_EMAIL)
    void editingOwnReply_afterFifteenMinutes_isRefused() throws Exception {
        final var replyId = addReply(REPLIER_ID, "Old reply", LocalDateTime.now().minusMinutes(20));

        mockMvc.perform(post("/bookdetails/replies/" + replyId + "/edit").with(csrf()).param("text", "Too late"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("15 minutes")));

        assertThat(replyText(replyId)).isEqualTo("Old reply");
    }

    @Test
    @WithMockUser(username = BYSTANDER_EMAIL)
    void editingSomeoneElsesReply_isForbidden() throws Exception {
        final var replyId = addReply(REPLIER_ID, "Paul's reply", LocalDateTime.now());

        mockMvc.perform(post("/bookdetails/replies/" + replyId + "/edit").with(csrf()).param("text", "Hijacked"))
                .andExpect(status().isForbidden());

        assertThat(replyText(replyId)).isEqualTo("Paul's reply");
    }

    // --- deleting

    @Test
    @WithMockUser(username = BYSTANDER_EMAIL)
    void deletingSomeoneElsesReply_isForbidden() throws Exception {
        final var replyId = addReply(REPLIER_ID, "Paul's reply", LocalDateTime.now());

        mockMvc.perform(post("/bookdetails/replies/" + replyId + "/delete").with(csrf()))
                .andExpect(status().isForbidden());

        assertThat(replyCount()).isEqualTo(1);
    }

    @Test
    @WithMockUser(username = BYSTANDER_EMAIL, authorities = "ROLE_ADMIN")
    void anAdmin_canDeleteSomeoneElsesReply() throws Exception {
        final var replyId = addReply(REPLIER_ID, "Paul's reply", LocalDateTime.now());

        mockMvc.perform(post("/bookdetails/replies/" + replyId + "/delete").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Paul's reply"))));

        assertThat(replyCount()).isZero();
    }

    // --- on the book page

    @Test
    @WithMockUser(username = BYSTANDER_EMAIL)
    void bookPage_showsHowManyReplies_hiddenUntilOpened_andOffersNoEditOnOthersReplies() throws Exception {
        addReply(REPLIER_ID, "First reply", LocalDateTime.now().minusMinutes(2));
        addReply(REVIEWER_ID, "Rita answers", LocalDateTime.now().minusMinutes(1));

        mockMvc.perform(get("/bookdetails/" + BOOK_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Show 2 replies")))
                .andExpect(content().string(containsString("Rita answers")))
                .andExpect(content().string(not(containsString("vb-replies open"))))
                .andExpect(content().string(not(containsString("vb-reply-edit-toggle"))));
    }

    @Test
    @WithMockUser(username = REPLIER_EMAIL)
    void bookPage_offersEdit_onlyOnTheViewersRecentReplies() throws Exception {
        addReply(REPLIER_ID, "Recent", LocalDateTime.now().minusMinutes(2));
        addReply(REPLIER_ID, "Old", LocalDateTime.now().minusHours(2));

        final var html = mockMvc.perform(get("/bookdetails/" + BOOK_ID))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(html.split("vb-reply-edit-toggle", -1)).hasSize(2);
    }

    private void addUser(long id, String name, String email) {
        jdbcTemplate.update("INSERT INTO user (id, name, last_name, email, password) VALUES (?, ?, ?, ?, ?)",
                id, name, "Tester", email, "password");
    }

    private long addReply(long authorId, String text, LocalDateTime createdAt) {
        jdbcTemplate.update("INSERT INTO review_reply (review_user_id, review_book_id, user_id, text, created_at) "
                + "VALUES (?, ?, ?, ?, ?)", REVIEWER_ID, BOOK_ID, authorId, text, createdAt);
        return jdbcTemplate.queryForObject("SELECT MAX(id) FROM review_reply", Long.class);
    }

    private String replyText(long replyId) {
        return jdbcTemplate.queryForObject("SELECT text FROM review_reply WHERE id = ?", String.class, replyId);
    }

    private int replyCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM review_reply WHERE review_user_id = ?",
                Integer.class, REVIEWER_ID);
    }
}
