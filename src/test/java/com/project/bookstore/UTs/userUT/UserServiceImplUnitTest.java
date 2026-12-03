package com.project.bookstore.UTs.userUT;

import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.projection.GenreCount;
import com.project.bookstore.repository.projection.ReaderCount;
import com.project.bookstore.service.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link UserServiceImpl}: it holds the rules for the two rankings, and the
 * repository does the counting (see BookProgressRepositoryIntegrationTest).
 * <p>
 * The rules pinned here: only books in state READ count, the home page shows the top 3 readers,
 * and a profile page shows the top 5 genres. The state is the bare code 3 on purpose, the value
 * stored in user_book.book_state.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplUnitTest {

    private static final int READ_CODE = 3;
    private static final Long USER_ID = 7L;

    @Mock
    private BookProgressRepository bookProgressRepository;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void getTopUsers_asksForTheThreeBiggestReadersOfFinishedBooks() {
        final var readers = List.of(mock(ReaderCount.class));
        when(bookProgressRepository.findTopReaders(READ_CODE, 3)).thenReturn(readers);

        assertThat(userService.getTopUsers()).isSameAs(readers);
    }

    @Test
    void getMostReadGenres_asksForTheUsersFiveMostReadGenresOfFinishedBooks() {
        final var genres = List.of(mock(GenreCount.class));
        when(bookProgressRepository.findMostReadGenres(USER_ID, READ_CODE, 5)).thenReturn(genres);

        assertThat(userService.getMostReadGenres(USER_ID)).isSameAs(genres);
    }
}
