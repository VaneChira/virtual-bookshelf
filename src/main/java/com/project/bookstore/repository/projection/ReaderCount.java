package com.project.bookstore.repository.projection;

/**
 *
 *   A projection is an interface with only getters.
 *   Spring Data creates an object from each SQL row and maps each column alias to the getter with the same name (booksRead → getBooksRead()
 */
public interface ReaderCount {
    Long getId();

    String getName();

    Long getBooksRead();
}
