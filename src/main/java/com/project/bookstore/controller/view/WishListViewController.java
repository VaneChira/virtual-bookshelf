package com.project.bookstore.controller.view;

import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class WishListViewController {
    @Autowired
    BookRepository bookRepository;

    @Autowired
    BookProgressRepository bookProgressRepository;

    @Autowired
    CurrentUser currentUser;

    @GetMapping("/wishlist")
    public String wishlist(Model model) {
        final var wishlistBooks = bookRepository.findAllWishlistByUser(currentUser.get().getId());
        model.addAttribute("books", wishlistBooks);

        return "wishlist";
    }

    @PostMapping("/wishlist/delete")
    public String delete(@ModelAttribute Book book) {
        final var bookProgressKey = new BookProgressKey(currentUser.get().getId(), book.getId());
        bookProgressRepository.deleteById(bookProgressKey);

        return "redirect:/wishlist";
    }
}

