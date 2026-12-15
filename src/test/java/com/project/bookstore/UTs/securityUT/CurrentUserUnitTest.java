package com.project.bookstore.UTs.securityUT;

import com.project.bookstore.model.User;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.security.RoleName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import java.util.Optional;

/**
 * CurrentUser turns Spring Security's logged-in user into the application's User, and answers
 * whether that user is an admin. Pure unit test: the security context is set by hand.
 */
@ExtendWith(MockitoExtension.class)
class CurrentUserUnitTest {

    private static final String EMAIL = "reader@example.test";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUser currentUser;

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void get_returnsTheUserWithTheLoggedInEmail() {
        final var user = new User();
        logInAs(EMAIL, "ROLE_USER");
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        assertThat(currentUser.get()).isSameAs(user);
        assertThat(currentUser.find()).containsSame(user);
    }

    @Test
    void find_isEmpty_whenNobodyIsLoggedIn() {
        assertThat(currentUser.find()).isEmpty();

        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThat(currentUser.find()).isEmpty();
        verifyNoInteractions(userRepository);
    }

    @Test
    void get_fails_whenNobodyIsLoggedIn() {
        assertThatThrownBy(() -> currentUser.get()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void isAdmin_onlyForTheAdminRole() {
        assertThat(currentUser.isAdmin()).isFalse();

        logInAs(EMAIL, "ROLE_USER");
        assertThat(currentUser.isAdmin()).isFalse();

        logInAs(EMAIL, RoleName.ROLE_ADMIN);
        assertThat(currentUser.isAdmin()).isTrue();
    }

    private static void logInAs(String email, String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, "n/a", List.of(new SimpleGrantedAuthority(role))));
    }
}
