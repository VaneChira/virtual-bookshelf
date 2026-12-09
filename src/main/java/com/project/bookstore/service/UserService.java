package com.project.bookstore.service;

import com.project.bookstore.model.User;
import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;

import java.util.List;
import java.util.Optional;

public interface UserService {
    List<GenreCount> getMostReadGenres(Long userId);

    List<ReaderCount> getTopUsers();

    Optional<User> findById(Long userId);

    /** How many books the user has on their wishlist. */
    Long getWishlistCount(Long userId);
}
