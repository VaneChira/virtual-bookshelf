package com.project.bookstore.controller.view;

import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.service.BookProgressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * The Set Progress buttons of the book page. Only the book's id is taken from the form:
 * what each button does to the shelf and to the page the user is on is BookProgressService's rule.
 */
@Controller
@RequestMapping("book-progress")
public class BookProgressViewController {
    @Autowired
    BookProgressService bookProgressService;

    @Autowired
    UserRepository userRepository;

    @PostMapping("/add-to-wishlist")
    public String addToWishlist(@ModelAttribute("book") Book book) {
        return changeState(book, BookStateEnum.WISHLIST);
    }

    @PostMapping("/add-to-currently-reading")
    public String addToCurrentlyReading(@ModelAttribute("book") Book book) {
        return changeState(book, BookStateEnum.CURRENTLY_READING);
    }

    @PostMapping("/add-to-read")
    public String addToRead(@ModelAttribute("book") Book book) {
        return changeState(book, BookStateEnum.READ);
    }

    @PostMapping("/reset-progress")
    public String resetProgress(@ModelAttribute("book") Book book) {
        bookProgressService.resetProgress(getLoggedUser().getId(), book.getId());
        return "redirect:/bookdetails/" + book.getId();
    }

    private String changeState(Book book, BookStateEnum state) {
        bookProgressService.changeState(getLoggedUser().getId(), book.getId(), state);
        return "redirect:/bookdetails/" + book.getId();
    }

    private com.project.bookstore.model.User getLoggedUser() {
        final var authentication = SecurityContextHolder.getContext().getAuthentication();
        final var user = (User) authentication.getPrincipal(); // user from spring security (not model)
        return userRepository.findByEmail(user.getUsername());
    }
}
