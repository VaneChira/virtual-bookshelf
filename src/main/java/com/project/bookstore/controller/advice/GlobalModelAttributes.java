package com.project.bookstore.controller.advice;

import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.GenreRepository;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.security.RoleName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Set;

/**
 * Adds the values every page needs to the Thymeleaf model, before any controller method runs:
 * <ul>
 *     <li>{@code currentUserName}: the logged-in user's first name, or {@code null} when nobody is logged in</li>
 *     <li>{@code loggedUserId}: the logged-in user's id, or {@code 0} when nobody is logged in</li>
 *     <li>{@code readBooksCount}: how many books the logged-in user has marked as read (shown in
 *     the footer), or {@code 0} when nobody is logged in</li>
 *     <li>{@code usedGenres}: the genres that have at least one book, for the genre menu</li>
 *     <li>{@code isAdmin}: whether the logged-in user has the admin role</li>
 * </ul>
 * Limited to the page controllers in {@code controller.view}: the REST controllers return JSON
 * and never render a template, so these values (and their database queries) would be wasted there.
 */
@ControllerAdvice(basePackages = "com.project.bookstore.controller.view")
public class GlobalModelAttributes {

    // the name Spring Security gives the authentication when nobody is logged in
    private static final String ANONYMOUS_USER = "anonymousUser";

    @Autowired
    UserRepository userRepository;

    @Autowired
    GenreRepository genreRepository;

    @Autowired
    BookProgressRepository bookProgressRepository;

    /**
     * Adds {@code currentUserName}, {@code loggedUserId} and {@code readBooksCount}. They all come
     * from the same user, so it is looked up once here rather than once per attribute.
     */
    @ModelAttribute
    public void addLoggedUserAttributes(Model model) {
        final var loggedInEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        if (loggedInEmail.equals(ANONYMOUS_USER)) {
            model.addAttribute("currentUserName", null);
            model.addAttribute("loggedUserId", 0L);
            model.addAttribute("readBooksCount", 0);
            return;
        }
        final var user = userRepository.findByEmail(loggedInEmail);
        model.addAttribute("currentUserName", user.getName());
        model.addAttribute("loggedUserId", user.getId());
        model.addAttribute("readBooksCount", bookProgressRepository.getNumberOfReadBooks(user.getId()));
    }

    @ModelAttribute("usedGenres")
    public Set<Genre> getAllGenres() {
        return genreRepository.getAllUsedGenres();
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin() {
        final var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && hasAdminName(auth);
    }

    private boolean hasAdminName(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority()
                        .equals(RoleName.ROLE_ADMIN));
    }
}
