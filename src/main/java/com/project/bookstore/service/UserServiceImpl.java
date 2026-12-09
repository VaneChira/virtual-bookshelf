package com.project.bookstore.service;

import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    /** Only finished books count towards the rankings below. */
    private static final int READ = BookStateEnum.READ.getCode();

    /** How many readers the home page's "Top Users" box shows. */
    private static final int TOP_USERS_LIMIT = 3;

    /** How many genres a profile page lists under "has read most in". */
    private static final int MOST_READ_GENRES_LIMIT = 5;

    private final BookProgressRepository bookProgressRepository;

    public UserServiceImpl(BookProgressRepository bookProgressRepo) {
        this.bookProgressRepository = bookProgressRepo;
    }

    @Override
    public List<GenreCount> getMostReadGenres(Long userId) {
        return bookProgressRepository.findMostReadGenres(userId, READ, MOST_READ_GENRES_LIMIT);
    }

    @Override
    public List<ReaderCount> getTopUsers() {
        return bookProgressRepository.findTopReaders(READ, TOP_USERS_LIMIT);
    }
}
