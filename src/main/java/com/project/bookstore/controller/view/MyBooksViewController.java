package com.project.bookstore.controller.view;

import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MyBooksViewController {
    private final CurrentUser currentUser;
    private final BookService bookService;
    private final BookProgressService bookProgressService;

    public MyBooksViewController(CurrentUser currentUser, BookService bookService, BookProgressService bookProgressService) {
        this.currentUser = currentUser;
        this.bookService = bookService;
        this.bookProgressService = bookProgressService;
    }

    @GetMapping("/mybooks")
    public String homeBooks(Model model) {
        final var userId = currentUser.get().getId();
        model.addAttribute("allbooks", bookService.findCurrentlyReadingAndReadByUser(userId));
        model.addAttribute("readbooks", bookService.findReadByUser(userId));
        model.addAttribute("readingbooks", bookService.findCurrentlyReadingByUser(userId));
        model.addAttribute("readingProgress", bookProgressService.percentReadOfCurrentlyReadingBooks(userId));
        return "mybooks";
    }
}
