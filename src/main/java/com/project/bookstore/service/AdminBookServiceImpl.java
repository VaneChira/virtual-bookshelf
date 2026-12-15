package com.project.bookstore.service;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Author;
import com.project.bookstore.model.Book;
import com.project.bookstore.model.Genre;
import com.project.bookstore.repository.AuthorRepository;
import com.project.bookstore.repository.GenreRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Service
public class AdminBookServiceImpl implements AdminBookService {

    private final BookService bookService;
    private final AuthorRepository authorRepository;
    private final GenreRepository genreRepository;
    private final CloudinaryService cloudinaryService;

    public AdminBookServiceImpl(BookService bookService, AuthorRepository authorRepository,
                                GenreRepository genreRepository, CloudinaryService cloudinaryService) {
        this.bookService = bookService;
        this.authorRepository = authorRepository;
        this.genreRepository = genreRepository;
        this.cloudinaryService = cloudinaryService;
    }

    @Override
    @Transactional
    public Book createBook(BookForm bookForm) throws IOException {
        final var book = toBook(bookForm);
        bookService.saveBook(book);
        log.info("Book {} \"{}\" created", book.getId(), book.getBookTitle());
        return book;
    }

    @Override
    @Transactional
    public Book updateBook(Long id, BookForm bookForm) throws IOException {
        final var book = bookService.updateBook(toBook(bookForm), id);
        log.info("Book {} \"{}\" updated", id, book.getBookTitle());
        return book;
    }

    /**
     * A new Book from the form's values, with its authors (bios set) and genres resolved.
     */
    private Book toBook(BookForm form) throws IOException {
        // upload first: if it fails, nothing has been written to the database yet
        final var imageUrl = uploadCover(form.getCoverImage());

        final var book = new Book();
        book.setBookTitle(form.getBookTitle());
        book.setDescription(form.getDescription());
        book.setPages(form.getPages());
        book.setYear(form.getYear());
        book.setLanguage(form.getLanguage());
        book.setImageUrl(imageUrl); // null when no new cover: updateBook then keeps the current one
        book.setAuthorInBooks(resolveAuthors(form));
        book.setGenresInBooks(resolveGenres(form));
        return book;
    }

    private String uploadCover(MultipartFile cover) throws IOException {
        if (cover == null || cover.isEmpty()) {
            return null;
        }
        return cloudinaryService.uploadImage(cover);
    }

    /**
     * Existing authors are reused, new ones created; each gets the bio at its position (validated before).
     */
    private Set<Author> resolveAuthors(BookForm form) {
        final var names = form.authorNameList();
        final var bios = form.getAuthorBios();
        final var authors = new HashSet<Author>();
        for (int i = 0; i < names.size(); i++) {
            var author = authorRepository.findByName(names.get(i));
            if (author == null) {
                author = new Author();
                author.setName(names.get(i));
            }
            author.setDescription(bios.get(i).trim());
            authors.add(authorRepository.save(author));
        }
        return authors;
    }

    private Set<Genre> resolveGenres(BookForm form) {
        final var genres = new HashSet<Genre>();
        for (String type : form.genreNameList()) {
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
}
