package com.project.bookstore.controller.view;

import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.service.BookProgressService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import static com.project.bookstore.model.BookStateEnum.*;

/**
 * The Set Progress buttons of the book page. Only the book's id is taken from the form:
 * what each button does to the shelf and to the page the user is on is BookProgressService's rule.
 */
@Controller
@RequestMapping("book-progress")
public class BookProgressViewController {
    private final BookProgressService bookProgressService;
    private final CurrentUser currentUser;

    public BookProgressViewController(BookProgressService bookProgressService, CurrentUser currentUser) {
        this.bookProgressService = bookProgressService;
        this.currentUser = currentUser;
    }

    @PostMapping("/add-to-wishlist")
    public String addToWishlist(@ModelAttribute("book") Book book) {
        return changeState(book, WISHLIST);
    }

    @PostMapping("/add-to-currently-reading")
    public String addToCurrentlyReading(@ModelAttribute("book") Book book) {
        return changeState(book, CURRENTLY_READING);
    }

    @PostMapping("/add-to-read")
    public String addToRead(@ModelAttribute("book") Book book) {
        return changeState(book, READ);
    }

    @PostMapping("/reset-progress")
    public String resetProgress(@ModelAttribute("book") Book book) {
        bookProgressService.resetProgress(currentUser.get().getId(), book.getId());
        return "redirect:/bookdetails/" + book.getId();
    }

    private String changeState(Book book, BookStateEnum state) {
        bookProgressService.changeState(currentUser.get().getId(), book.getId(), state);
        return "redirect:/bookdetails/" + book.getId();
    }
}
