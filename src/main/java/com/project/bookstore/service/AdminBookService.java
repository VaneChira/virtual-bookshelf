package com.project.bookstore.service;

import com.project.bookstore.form.BookForm;
import com.project.bookstore.model.Book;

import java.io.IOException;

/** Turns a validated admin book form into a saved book: authors (with bios), genres and cover.
 * Methods throw IOException because uploading the cover to Cloudinary can fail with this exception. */
public interface AdminBookService {

    Book createBook(BookForm bookForm) throws IOException;

    Book updateBook(Long id, BookForm bookForm) throws IOException;
}
