package com.project.bookstore.service;

import com.project.bookstore.model.User;

import java.util.Map;

public interface UserService {
    Map<String, Integer> getMostReadGenres(Long userId);

    Map<User, Integer> getTopUsers();
}
