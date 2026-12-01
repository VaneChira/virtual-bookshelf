package com.project.bookstore.UTs.bookUT;

import com.project.bookstore.model.Book;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.service.BookProgressServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link BookProgressServiceImpl#percentReadOfCurrentlyReadingBooks}:
 * BookProgressRepository is mocked, no Spring context and no database.
 */
@ExtendWith(MockitoExtension.class)
class BookProgressServiceImplUnitTest {

    private static final Long USER_ID = 7L;
    // BookStateEnum.CURRENTLY_READING's number in the database
    private static final Integer CURRENTLY_READING = 2;

    @Mock
    private BookProgressRepository bookProgressRepository;

    @InjectMocks
    private BookProgressServiceImpl bookProgressService;

    @Test
    void percentRead_returnsWholePercentagePerBook_keyedByBookId() {
        when(bookProgressRepository.findAllByUserIdAndBookState(USER_ID, CURRENTLY_READING))
                .thenReturn(List.of(progress(1L, 450L, 200L), progress(2L, 300L, 150L)));

        final var result = bookProgressService.percentReadOfCurrentlyReadingBooks(USER_ID);

        // 200 * 100 / 450 = 44.4 -> 44 (rounded down, as on the book details page)
        assertThat(result).containsExactlyInAnyOrderEntriesOf(Map.of(1L, 44L, 2L, 50L));
        verify(bookProgressRepository).findAllByUserIdAndBookState(USER_ID, CURRENTLY_READING);
    }

    @Test
    void percentRead_isZero_whenNoPageHasBeenEnteredYet() {
        when(bookProgressRepository.findAllByUserIdAndBookState(USER_ID, CURRENTLY_READING))
                .thenReturn(List.of(progress(1L, 300L, null)));

        assertThat(bookProgressService.percentReadOfCurrentlyReadingBooks(USER_ID)).containsEntry(1L, 0L);
    }

    @Test
    void percentRead_isZero_whenTheBookHasNoPageCount() {
        when(bookProgressRepository.findAllByUserIdAndBookState(USER_ID, CURRENTLY_READING))
                .thenReturn(List.of(progress(1L, null, 40L), progress(2L, 0L, 40L)));

        assertThat(bookProgressService.percentReadOfCurrentlyReadingBooks(USER_ID))
                .containsExactlyInAnyOrderEntriesOf(Map.of(1L, 0L, 2L, 0L));
    }

    @Test
    void percentRead_neverGoesAbove100() {
        when(bookProgressRepository.findAllByUserIdAndBookState(USER_ID, CURRENTLY_READING))
                .thenReturn(List.of(progress(1L, 100L, 120L)));

        assertThat(bookProgressService.percentReadOfCurrentlyReadingBooks(USER_ID)).containsEntry(1L, 100L);
    }

    @Test
    void percentRead_isEmpty_whenTheUserIsNotReadingAnything() {
        when(bookProgressRepository.findAllByUserIdAndBookState(USER_ID, CURRENTLY_READING))
                .thenReturn(List.of());

        assertThat(bookProgressService.percentReadOfCurrentlyReadingBooks(USER_ID)).isEmpty();
    }

    private static BookProgress progress(Long bookId, Long totalPages, Long pagesRead) {
        final var book = new Book();
        book.setId(bookId);
        book.setPages(totalPages);
        return BookProgress.builder()
                .book(book)
                .progressPage(pagesRead)
                .bookState(CURRENTLY_READING)
                .build();
    }
}
