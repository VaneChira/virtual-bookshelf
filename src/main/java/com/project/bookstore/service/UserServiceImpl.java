package com.project.bookstore.service;

import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    /** Only finished books count towards the rankings below. */
    private static final int READ = BookStateEnum.READ.getCode();

    /** How many readers the home page's "Top Users" box shows. */
    private static final int TOP_USERS_LIMIT = 3;

    /** How many genres a profile page lists under "has read most in". */
    private static final int MOST_READ_GENRES_LIMIT = 5;

    private final BookProgressRepository bookProgressRepository;
    private final UserRepository userRepository;

    public UserServiceImpl(BookProgressRepository bookProgressRepo, UserRepository userRepo) {
        this.bookProgressRepository = bookProgressRepo;
        this.userRepository = userRepo;
    }

    @Override
    public List<GenreCount> getMostReadGenres(Long userId) {
        return bookProgressRepository.findMostReadGenres(userId, READ, MOST_READ_GENRES_LIMIT);
    }

    @Override
    public List<ReaderCount> getTopUsers() {
        return bookProgressRepository.findTopReaders(READ, TOP_USERS_LIMIT);
    }

    @Override
    public Optional<User> findById(Long userId) {
        return userRepository.findById(userId);
    }

    @Override
    public Long getWishlistCount(Long userId) {
        return userRepository.getWishlistCountByUserId(userId);
    }
}
