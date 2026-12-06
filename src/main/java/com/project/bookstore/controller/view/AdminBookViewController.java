package com.project.bookstore.controller.view;

import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import com.project.bookstore.service.BookService;
import com.project.bookstore.service.CloudinaryService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Arrays.stream;
import static java.util.List.of;
import static org.springframework.http.ResponseEntity.notFound;
import static org.springframework.http.ResponseEntity.ok;

/**
 * Admin book management (list/add/edit/delete), server-rendered via Thymeleaf.
 * Everything here lives under /admin/**, already restricted to ROLE_ADMIN by
 * SecurityConfiguration, so no per-method @PreAuthorize is needed on top of that.
 */
@Controller
public class AdminBookViewController {

    private final BookService bookService;
    private final AuthorRepository authorRepository;
    private final GenreRepository genreRepository;
    private final CloudinaryService cloudinaryService;

    public AdminBookViewController(BookService bookService, AuthorRepository authorRepository, GenreRepository genreRepository, CloudinaryService cloudinaryService) {
        this.bookService = bookService;
        this.authorRepository = authorRepository;
        this.genreRepository = genreRepository;
        this.cloudinaryService = cloudinaryService;
    }

    private static final int PAGE_SIZE = 10;
    private static final int AUTHOR_BIO_MAX_LENGTH = 1000;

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
        model.addAttribute("book", new Book());
        return "admin/book-form";
    }

    //  if the admin submits the form without picking a file, coverImage is usually not null — HTML file inputs still submit an empty multipart part
    //  (size 0) even when nothing's selected -> hence the two condition check
    @PostMapping("/admin/books")
    public String createBook(@Valid @ModelAttribute Book book,
                              BindingResult bindingResult,
                              @RequestParam(required = false) String authorNames,
                              @RequestParam(required = false) String genreNames,
                              @RequestParam(required = false) MultipartFile coverImage,
                              @RequestParam MultiValueMap<String, String> params,
                              RedirectAttributes redirectAttributes) throws IOException {

        final List<String> authorBios = params.getOrDefault("authorBios", of());
        validateAuthorAndGenrePresence(bindingResult, authorNames, genreNames);
        validateAuthorBios(bindingResult, authorNames, authorBios);

        if (coverImage == null || coverImage.isEmpty()) {
            bindingResult.rejectValue("imageUrl", "required", "A cover image is required");
        }

        if (bindingResult.hasErrors()) {
            return "admin/book-form";
        }

        applyAuthorGenreAndImage(book, authorNames, authorBios, genreNames, coverImage);
        bookService.saveBook(book);
        redirectAttributes.addFlashAttribute("successMessage", "\"" + book.getBookTitle() + "\" was added successfully.");
        return "redirect:/admin";
    }

    @GetMapping("/admin/books/{id}/edit")
    public String editBookForm(@PathVariable Long id, Model model) {
        model.addAttribute("book", bookService.findBookById(id));
        return "admin/book-form";
    }

    @PostMapping("/admin/books/{id}")
    public String updateBook(@PathVariable Long id,
                              @Valid @ModelAttribute Book book,
                              BindingResult bindingResult,
                              @RequestParam(required = false) String authorNames,
                              @RequestParam(required = false) String genreNames,
                              @RequestParam(required = false) MultipartFile coverImage,
                             @RequestParam MultiValueMap<String, String> params,
                             RedirectAttributes redirectAttributes) throws IOException {

        final List<String> authorBios = params.getOrDefault("authorBios", of());
        validateAuthorAndGenrePresence(bindingResult, authorNames, genreNames);
        validateAuthorBios(bindingResult, authorNames, authorBios);

        if (bindingResult.hasErrors()) {
            return "admin/book-form";
        }

        applyAuthorGenreAndImage(book, authorNames, authorBios, genreNames, coverImage);
        bookService.updateBook(book, id);
        redirectAttributes.addFlashAttribute("successMessage", "\"" + book.getBookTitle() + "\" was updated successfully.");
        return "redirect:/admin";
    }

    @PostMapping("/admin/books/{id}/delete")
    public String deleteBook(@PathVariable Long id) {
        bookService.deleteBookById(id);
        return "redirect:/admin";
    }

    /**
     * It takes an author's name and returns that author's bio as plain text.
     * The form's script calls it as you type, to fill in the bio box.
     */
    @GetMapping(value = "/admin/authors/bio", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public ResponseEntity<String> authorBio(@RequestParam String name) {
        final var author = authorRepository.findByName(name.trim());
        if (author == null) {
            return notFound().build();
        }
        return ok(author.getDescription() == null ? "" : author.getDescription());
    }

    @GetMapping(value = "/admin/authors/suggestions", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<String> authorSuggestions(@RequestParam String q) {
        final var query = q.trim();
        if (query.length() < 2) {
            return of();
        }
        return authorRepository.findTop8ByNameContainingIgnoreCaseOrderByNameAsc(query).stream()
                .map(Author::getName)
                .toList();
    }

    private void validateAuthorAndGenrePresence(BindingResult bindingResult, String authorNames, String genreNames) {
        if (authorNames == null || authorNames.isBlank()) {
            bindingResult.rejectValue("authorInBooks", "required", "At least one author is required");
        }
        if (genreNames == null || genreNames.isBlank()) {
            bindingResult.rejectValue("genresInBooks", "required", "At least one genre is required");
        }
    }

    private void validateAuthorBios(BindingResult bindingResult, String authorNames, List<String> authorBios) {
        final var names = splitNames(authorNames);
        if (names.isEmpty()) {
            return; // "At least one author is required" already covers this
        }
        if (authorBios.size() != names.size() || authorBios.stream().anyMatch(String::isBlank)) {
            bindingResult.rejectValue("authorInBooks", "required", "Every author needs a bio");
        } else if (authorBios.stream().anyMatch(bio -> bio.trim().length() > AUTHOR_BIO_MAX_LENGTH)) {
            bindingResult.rejectValue("authorInBooks", "tooLong",
                    "An author bio can be at most " + AUTHOR_BIO_MAX_LENGTH + " characters");
        }
    }

    private void applyAuthorGenreAndImage(Book book, String authorNames, List<String> authorBios,
                                          String genreNames, MultipartFile coverImage) throws IOException {
        book.setAuthorInBooks(resolveAuthors(authorNames, authorBios));
        book.setGenresInBooks(resolveGenres(genreNames));
        if (coverImage != null && !coverImage.isEmpty()) {
            book.setImageUrl(cloudinaryService.uploadImage(coverImage));
        }
    }

    private Set<Author> resolveAuthors(String authorNames, List<String> authorBios) {
        final var names = splitNames(authorNames);
        final var authors = new HashSet<Author>();
        for (int i = 0; i < names.size(); i++) {
            var author = authorRepository.findByName(names.get(i));
            if (author == null) {
                author = new Author();
                author.setName(names.get(i));
            }
            author.setDescription(authorBios.get(i).trim());
            authors.add(authorRepository.save(author));
        }
        return authors;
    }

    private Set<Genre> resolveGenres(String genreNames) {
        final var genres = new HashSet<Genre>();
        for (String type : splitNames(genreNames)) {
            final var existing = genreRepository.findByType(type);
            if (existing != null) {
                genres.add(existing);
            } else {
                final var newGenre = new Genre();
                newGenre.setType(type);
                genres.add(genreRepository.save(newGenre));
            }
        }
        return genres;
    }

    private List<String> splitNames(String commaSeparated) {
        if (commaSeparated == null || commaSeparated.isBlank()) {
            return of();
        }
        return stream(commaSeparated.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }
}
