package com.project.bookstore.service;

import com.project.bookstore.model.Book;

import java.util.List;

/**
 * What a search found: the books, best match first, and whether some of the search's words found
 * nothing at all (the books then match only the other words; false when no book was found).
 */
public record BookSearchResult(List<Book> books, boolean someWordsNotFound) {

    static final BookSearchResult NOTHING = new BookSearchResult(List.of(), false);
}
