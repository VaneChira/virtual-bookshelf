package com.project.bookstore.controller.view;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import com.project.bookstore.service.AdminBookService;
import com.project.bookstore.service.BookService;
import com.project.bookstore.validation.BookFormValidator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.io.IOException;

/**
 * Admin book management (list/add/edit/delete), server-rendered via Thymeleaf.
 * Everything here lives under /admin/**, already restricted to ROLE_ADMIN by
 * SecurityConfiguration, so no per-method @PreAuthorize is needed on top of that.
 * The form's rules live in BookForm (annotations) and BookFormValidator; saving lives in AdminBookService.
 */
@Controller
public class AdminBookViewController {

    private static final int PAGE_SIZE = 10;
    private static final String BOOK_FORM = "admin/book-form";

    private final BookService bookService;
    private final AdminBookService adminBookService;
    private final BookFormValidator bookFormValidator;
    private final AuthorRepository authorRepository;
    private final GenreRepository genreRepository;

    public AdminBookViewController(BookService bookService, AdminBookService adminBookService,
                                   BookFormValidator bookFormValidator, AuthorRepository authorRepository,
                                   GenreRepository genreRepository) {
        this.bookService = bookService;
        this.adminBookService = adminBookService;
        this.bookFormValidator = bookFormValidator;
        this.authorRepository = authorRepository;
        this.genreRepository = genreRepository;
    }

    // @Valid on the "book" form runs BookForm's annotations and this validator together
    @InitBinder("book")
    void initBookBinder(WebDataBinder binder) {
        binder.addValidators(bookFormValidator);
    }

    @GetMapping("/admin")
    public String dashboard(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "newest") String sort,
                            Model model) {
        final var direction = "oldest".equals(sort) ? Sort.Direction.ASC : Sort.Direction.DESC;
        final var books = bookService.findAll(PageRequest.of(page, PAGE_SIZE, Sort.by(direction, "id")));
        model.addAttribute("books", books);
        model.addAttribute("sort", sort);
        model.addAttribute("totalBooks", books.getTotalElements());
        model.addAttribute("totalAuthors", authorRepository.count());
        model.addAttribute("totalGenres", genreRepository.count());
        return "admin/dashboard";
    }

    @GetMapping("/admin/books/new")
    public String newBookForm(Model model) {
        model.addAttribute("book", new BookForm());
        return BOOK_FORM;
    }

    @PostMapping("/admin/books")
    public String createBook(@Valid @ModelAttribute("book") BookForm bookForm, BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) throws IOException {
        if (bindingResult.hasErrors()) {
            return BOOK_FORM;
        }
        final var book = adminBookService.createBook(bookForm);
        redirectAttributes.addFlashAttribute("successMessage", "\"" + book.getBookTitle() + "\" was added successfully.");
        return "redirect:/admin";
    }

    @GetMapping("/admin/books/{id}/edit")
    public String editBookForm(@PathVariable Long id, Model model) {
        model.addAttribute("book", BookForm.from(bookService.findBookById(id)));
        return BOOK_FORM;
    }

    @PostMapping("/admin/books/{id}")
    public String updateBook(@PathVariable Long id,
                             @Valid @ModelAttribute("book") BookForm bookForm, BindingResult bindingResult,
                             RedirectAttributes redirectAttributes) throws IOException {
        if (bindingResult.hasErrors()) {
            return BOOK_FORM;
        }
        final var book = adminBookService.updateBook(id, bookForm);
        redirectAttributes.addFlashAttribute("successMessage", "\"" + book.getBookTitle() + "\" was updated successfully.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/books/{id}/delete")
    public String deleteBook(@PathVariable Long id) {
        bookService.deleteBookById(id);
        return "redirect:/admin";
    }
}
