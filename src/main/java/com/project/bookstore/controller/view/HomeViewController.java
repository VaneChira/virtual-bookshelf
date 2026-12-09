package com.project.bookstore.controller.view;

import com.project.bookstore.repository.BookRepository;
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
    private final BookRepository bookRepository;

    public HomeViewController(BookService bookService, UserService userService, BookProgressService bookProgressService,
                              BookRepository bookRepo) {
        this.bookService = bookService;
        this.userService = userService;
        this.bookProgressService = bookProgressService;
        this.bookRepository = bookRepo;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String viewInHomePage(Model model, @RequestParam(required = false) String keyword,
                                 @ModelAttribute("loggedUserId") Long userId) {
        model.addAttribute("books", bookService.listAll(keyword));
        model.addAttribute("keyword", keyword);
        model.addAttribute("wishlistBooks", bookRepository.findAllWishlistByUser(userId));
        model.addAttribute("readingbooks", bookRepository.findAllCurrentlyReadingByUser(userId));
        model.addAttribute("readingProgress", bookProgressService.percentReadOfCurrentlyReadingBooks(userId));
        model.addAttribute("recommendationBooks", bookService.getStatelessBooksByUserId(userId));
        model.addAttribute("topUsersByBooksRead", userService.getTopUsers());
        return "index";
    }
}
