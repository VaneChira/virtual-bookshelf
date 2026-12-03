package com.project.bookstore.service;

import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;

import java.util.List;

public interface UserService {
    List<GenreCount> getMostReadGenres(Long userId);

    List<ReaderCount> getTopUsers();
}
