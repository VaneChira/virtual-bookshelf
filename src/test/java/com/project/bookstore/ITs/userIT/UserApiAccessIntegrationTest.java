package com.project.bookstore.ITs.userIT;

import com.project.bookstore.BaseTest;
import com.project.bookstore.model.Role;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Guards the user-management API under /users, which was removed on purpose.
 * <p>
 * It used to be UserRestController (list, get, add, update and delete users). SecurityConfiguration
 * had no rule for /users/**, so it fell under {@code anyRequest().authenticated()}: anyone who
 * registered could list every user with their password field, change or delete any account, and,
 * since updateUser saved the whole request body, most likely give themselves the admin role.
 * Nothing in the app called it, so it was deleted.
 * <p>
 * Today these tests pass because the endpoints answer 404. If the controller (or anything else
 * under /users) comes back, they keep passing only when it is secured:
 * <ul>
 *     <li>add {@code .antMatchers("/users/**").hasAuthority(RoleName.ROLE_ADMIN)} to
 *     SecurityConfiguration, before {@code anyRequest()}, so normal users get 403;</li>
 *     <li>keep the password out of the JSON, e.g.
 *     {@code @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)} on User.password;</li>
 *     <li>encode the password (PasswordEncoder) before saving a user created through the API.</li>
 * </ul>
 * A normal user must get 403 or 404 from every endpoint and must not be able to change anything.
 */
@AutoConfigureMockMvc
public class UserApiAccessIntegrationTest extends BaseTest {

    private static final String READER_EMAIL = "anne@example.com";
    private static final Long READER_ID = 2L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    @WithMockUser(username = READER_EMAIL, authorities = "ROLE_USER")
    void when_normalUserListsUsers_then_accessIsRefused_andNoUserDataIsReturned() throws Exception {
        mockMvc.perform(get("/users/getAllUsers"))
                .andExpect(status().is(notReachable()))
                .andExpect(content().string(not(containsString("@example.com"))))
                .andExpect(content().string(not(containsString("password"))));
    }

    @Test
    @WithMockUser(username = READER_EMAIL, authorities = "ROLE_USER")
    void when_normalUserReadsAnotherUser_then_accessIsRefused() throws Exception {
        mockMvc.perform(get("/users/getUserById/1"))
                .andExpect(status().is(notReachable()))
                .andExpect(content().string(not(containsString("password"))));
    }

    @Test
    @WithMockUser(username = READER_EMAIL, authorities = "ROLE_USER")
    void when_normalUserAddsAUser_then_accessIsRefused_andNothingIsSaved() throws Exception {
        final var usersBefore = userRepository.count();

        mockMvc.perform(post("/users/addUser").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Intruder\",\"email\":\"intruder@example.test\",\"password\":\"x\"}"))
                .andExpect(status().is(notReachable()));

        assertThat(userRepository.count()).isEqualTo(usersBefore);
    }

    /**
     * The most dangerous case: updateUser saved the whole request body, roles included, so a
     * normal user could send their own id with the admin role (role 2 in db/init.sql).
     */
    @Test
    @WithMockUser(username = READER_EMAIL, authorities = "ROLE_USER")
    void when_normalUserUpdatesThemselvesToAdmin_then_accessIsRefused_andNothingChanges() throws Exception {
        mockMvc.perform(put("/users/updateUser/" + READER_ID).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hacked\",\"email\":\"" + READER_EMAIL + "\",\"roles\":[{\"id\":2}]}"))
                .andExpect(status().is(notReachable()));

        final var reader = userRepository.findById(READER_ID).orElseThrow();
        assertThat(reader.getName()).isEqualTo("Anne");
        assertThat(reader.getRoles()).extracting(Role::getName).doesNotContain("ROLE_ADMIN");
    }

    @Test
    @WithMockUser(username = READER_EMAIL, authorities = "ROLE_USER")
    void when_normalUserDeletesAnotherUser_then_accessIsRefused_andTheUserStillExists() throws Exception {
        // a throwaway victim, so a regression here cannot delete a seeded user other tests rely on
        final var victim = new User();
        victim.setName("Victim");
        victim.setEmail("victim@example.test");
        final var saved = userRepository.save(victim);
        try {
            mockMvc.perform(delete("/users/deleteUserById/" + saved.getId()).with(csrf()))
                    .andExpect(status().is(notReachable()));

            assertThat(userRepository.existsById(saved.getId())).isTrue();
        } finally {
            if (userRepository.existsById(saved.getId())) {
                userRepository.deleteById(saved.getId());
            }
        }
    }

    /**
     * Even an admin must never receive password hashes from the API.
     */
    @Test
    @WithMockUser(username = "admin@example.test", authorities = "ROLE_ADMIN")
    void when_adminListsUsers_then_passwordsAreNeverReturned() throws Exception {
        mockMvc.perform(get("/users/getAllUsers"))
                .andExpect(content().string(not(containsString("password"))));
    }

    /** 404 while the API does not exist; 403 once it exists and is admin-only. */
    private static org.hamcrest.Matcher<Integer> notReachable() {
        return anyOf(is(403), is(404));
    }
}
