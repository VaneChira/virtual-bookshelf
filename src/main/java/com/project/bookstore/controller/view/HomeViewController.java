package com.project.bookstore.controller.view;

import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.Map;

import static java.util.Collections.reverseOrder;
import static java.util.Map.Entry.comparingByValue;
import static java.util.stream.Collectors.toMap;

@Controller
public class HomeViewController {

    private static final int TOP_USERS_LIMIT = 3;

    @Autowired
    BookService bookService;

    @Autowired
    UserService userService;

    @Autowired
    BookProgressService bookProgressService;

    @Autowired
    BookRepository bookRepository;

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
        model.addAttribute("topUsersByBooksRead", getTopUsers());
        return "index";
    }

    private LinkedHashMap<com.project.bookstore.model.User, Integer> getTopUsers() {
        return userService.getTopUsers().entrySet()
                .stream()
                .sorted(reverseOrder(comparingByValue()))
                .limit(TOP_USERS_LIMIT)
                .collect(toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (e1, e2) -> e1, LinkedHashMap::new));
    }

}
