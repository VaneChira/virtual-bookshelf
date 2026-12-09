package com.project.bookstore.controller.view;

import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.service.BookProgressService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MyBooksViewController {
    private final CurrentUser currentUser;
    private final BookRepository bookRepository;
    private final BookProgressService bookProgressService;

    public MyBooksViewController(CurrentUser currentUser, BookRepository bookRepo, BookProgressService bookProgressService) {
        this.currentUser = currentUser;
        this.bookRepository = bookRepo;
        this.bookProgressService = bookProgressService;
    }

    @GetMapping("/mybooks")
    public String homeBooks(Model model) {
        final var userId = currentUser.get().getId();
        model.addAttribute("allbooks", bookRepository.findAllCurrentlyReadingAndReadByUser(userId));
        model.addAttribute("readbooks", bookRepository.findAllReadByUser(userId));
        model.addAttribute("readingbooks", bookRepository.findAllCurrentlyReadingByUser(userId));
        model.addAttribute("readingProgress", bookProgressService.percentReadOfCurrentlyReadingBooks(userId));
        return "mybooks";
    }
}
