package com.project.bookstore.controller.view;

import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/user")
public class UserViewController {
    private final UserService userService;
    private final BookService bookService;
    private final BookProgressService bookProgressService;

    public UserViewController(UserService userService, BookService bookService,
                              BookProgressService bookProgressService) {
        this.userService = userService;
        this.bookService = bookService;
        this.bookProgressService = bookProgressService;
    }

    @GetMapping("/{id}")
    public String userProfile(@PathVariable("id") Long userId, Model model) {
        final var userOpt = userService.findById(userId);
        if (userOpt.isEmpty()) {
            return "redirect:/";
        }

        final var readBooks = bookService.findReadByUser(userId);
        final var currentlyReadingBooks = bookService.findCurrentlyReadingByUser(userId);

        model.addAttribute("user", userOpt.get());
        model.addAttribute("numberOfWishlist", bookProgressService.countWishlistBooks(userId));
        model.addAttribute("numberOfCurrentlyReading", currentlyReadingBooks.size());
        model.addAttribute("numberOfRead", readBooks.size());
        model.addAttribute("mostReadGenres", userService.getMostReadGenres(userId));
        model.addAttribute("readBooks", readBooks);
        model.addAttribute("currentlyReadingBooks", currentlyReadingBooks);
        return "userprofile";
    }
}
