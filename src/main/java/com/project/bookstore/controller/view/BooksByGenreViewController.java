package com.project.bookstore.controller.view;

import com.project.bookstore.model.Genre;
import com.project.bookstore.service.GenreService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class BooksByGenreViewController {
    private final GenreService genreService;

    public BooksByGenreViewController(GenreService genreService) {
        this.genreService = genreService;
    }

    @GetMapping("/books-by-genre/{id}")
    public String bookDetails(@PathVariable("id") Long id, Model model) {
        final var optionalGenre = genreService.findById(id);

        if (optionalGenre.isPresent()) {
            Genre genre = optionalGenre.get();
            model.addAttribute("books", genre.getBooksForGenre());
            model.addAttribute("genre", genre.getType());
            model.addAttribute("genreDescription", genre.getDescription());
            return "books-by-genre";
        }
        else {
            return "redirect:/";
        }
    }
}