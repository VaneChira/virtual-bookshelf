package com.project.bookstore.ITs;

import com.project.bookstore.BaseTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Smoke test proving the seed data from {@code db/init.sql} is loaded into the shared
 * Testcontainers MySQL instance. (That the container runs and Spring is connected to it
 * is already proven by every other integration test.)
 */
public class DatabaseIntegrationTest extends BaseTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void seedDataIsLoaded() {
        Integer users = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM user", Integer.class);
        Integer genres = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM genres", Integer.class);
        assertEquals(2, users);
        assertEquals(3, genres);
    }
}
