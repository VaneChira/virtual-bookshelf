package com.project.bookstore.controller.rest;


import com.project.bookstore.model.Book;
import com.project.bookstore.service.BookService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookSearchRestController {

    private final BookService bookService;

    public BookSearchRestController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/suggestions")
    public List<Book> suggestions(@RequestParam String keyword) {
        return bookService.findSuggestions(keyword);
    }
}
