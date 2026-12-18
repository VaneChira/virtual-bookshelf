package com.project.bookstore.controller.view;

import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeViewController {

    private final BookService bookService;
    private final UserService userService;
    private final BookProgressService bookProgressService;

    public HomeViewController(BookService bookService, UserService userService, BookProgressService bookProgressService) {
        this.bookService = bookService;
        this.userService = userService;
        this.bookProgressService = bookProgressService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String viewInHomePage(Model model, @RequestParam(required = false) String keyword,
                                 @ModelAttribute("loggedUserId") Long userId) {
        final var searchResult = bookService.search(keyword);
        model.addAttribute("books", searchResult.books());
        model.addAttribute("someWordsNotFound", searchResult.someWordsNotFound());
        model.addAttribute("keyword", keyword);
        model.addAttribute("wishlistBooks", bookService.findWishlistByUser(userId));
        model.addAttribute("readingbooks", bookService.findCurrentlyReadingByUser(userId));
        model.addAttribute("readingProgress", bookProgressService.percentReadOfCurrentlyReadingBooks(userId));
        model.addAttribute("recommendationBooks", bookService.getStatelessBooksByUserId(userId));
        model.addAttribute("topUsersByBooksRead", userService.getTopUsers());
        return "index";
    }
}
