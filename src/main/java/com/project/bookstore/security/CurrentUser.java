package com.project.bookstore.security;

import com.project.bookstore.model.User;
import com.project.bookstore.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

import static com.project.bookstore.security.RoleName.ROLE_ADMIN;
import static java.util.Optional.empty;
import static java.util.Optional.ofNullable;

/**
 * Who is making the current request: the one place that reads Spring Security's logged-in
 * user and turns it into this application's {@link User}. Controllers inject it instead of
 * each repeating the lookup.
 */
@Component
public class CurrentUser {

    private final UserRepository userRepository;

    public CurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** The logged-in user, for pages only a logged-in user can reach. */
    public User get() {
        return find().orElseThrow(() -> new IllegalStateException("No user is logged in"));
    }

    /** The logged-in user, or empty when nobody is logged in (pages anyone can open, like the login page). */
    public Optional<User> find() {
        final var authentication = authentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return empty();
        }
        // the name Spring Security logs a user in under is their email
        return ofNullable(userRepository.findByEmail(authentication.getName()));
    }

    public boolean isAdmin() {
        final var authentication = authentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> Objects.equals(authority.getAuthority(), ROLE_ADMIN));
    }

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
