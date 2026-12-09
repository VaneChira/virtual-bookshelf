package com.project.bookstore.controller.view;

import com.project.bookstore.model.Book;
import com.project.bookstore.security.CurrentUser;
import com.project.bookstore.service.BookProgressService;
import com.project.bookstore.service.BookService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class WishListViewController {
    private final BookService bookService;
    private final BookProgressService bookProgressService;
    private final CurrentUser currentUser;

    public WishListViewController(BookService bookService, BookProgressService bookProgressService,
                                  CurrentUser currentUser) {
        this.bookService = bookService;
        this.bookProgressService = bookProgressService;
        this.currentUser = currentUser;
    }

    @GetMapping("/wishlist")
    public String wishlist(Model model) {
        final var wishlistBooks = bookService.findWishlistByUser(currentUser.get().getId());
        model.addAttribute("books", wishlistBooks);

        return "wishlist";
    }

    @PostMapping("/wishlist/delete")
    public String delete(@ModelAttribute Book book) {
        bookProgressService.removeFromWishlist(currentUser.get().getId(), book.getId());

        return "redirect:/wishlist";
    }
}

