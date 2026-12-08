package com.project.bookstore.controller.view;

import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/user")
public class UserViewController {
    @Autowired
    UserRepository userRepository;

    @Autowired
    UserService userService;

    @Autowired
    BookRepository bookRepository;

    @GetMapping("/{id}")
    public String userProfile(@PathVariable("id") Long userId, Model model) {
        final var userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return "redirect:/";
        }

        final var readBooks = bookRepository.findAllReadByUser(userId);
        final var currentlyReadingBooks = bookRepository.findAllCurrentlyReadingByUser(userId);

        model.addAttribute("user", userOpt.get());
        model.addAttribute("numberOfWishlist", userRepository.getWishlistCountByUserId(userId));
        model.addAttribute("numberOfCurrentlyReading", currentlyReadingBooks.size());
        model.addAttribute("numberOfRead", readBooks.size());
        model.addAttribute("mostReadGenres", userService.getMostReadGenres(userId));
        model.addAttribute("readBooks", readBooks);
        model.addAttribute("currentlyReadingBooks", currentlyReadingBooks);
        return "userprofile";
    }
}
