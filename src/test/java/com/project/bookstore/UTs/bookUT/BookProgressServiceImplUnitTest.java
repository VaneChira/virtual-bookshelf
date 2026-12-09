package com.project.bookstore.UTs.bookUT;

import com.project.bookstore.model.Book;
import com.project.bookstore.exception.PreconditionFailedException;
import com.project.bookstore.exception.ResourceNotFoundException;
import com.project.bookstore.model.BookProgress;
import com.project.bookstore.model.BookProgressKey;
import com.project.bookstore.model.BookStateEnum;
import com.project.bookstore.model.User;
import com.project.bookstore.repository.BookProgressRepository;
import com.project.bookstore.repository.BookRepository;
import com.project.bookstore.repository.UserRepository;
import com.project.bookstore.service.BookProgressServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pure unit test for {@link BookProgressServiceImpl#percentReadOfCurrentlyReadingBooks} and
 * the shelf rules ({@link BookProgressServiceImpl#updatePages}, changeState, resetProgress): the repositories are mocked, no Spring context and no database.
 */
@ExtendWith(MockitoExtension.class)
class BookProgressServiceImplUnitTest {

    private static final Long USER_ID = 7L;
    // BookStateEnum.CURRENTLY_READING's number in the database
    private static final Integer CURRENTLY_READING = 2;
    // BookStateEnum.READ's number in the database
    private static final Integer READ = 3;
    // BookStateEnum.WISHLIST's number in the database
    private static final Integer WISHLIST = 1;
    private static final Long BOOK_ID = 3L;
    private static final BookProgressKey KEY = new BookProgressKey(USER_ID, BOOK_ID);

    @Mock
    private BookProgressRepository bookProgressRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookProgressServiceImpl bookProgressService;

    @Test
    void updatePages_keepsTheBookAsCurrentlyReading_beforeTheLastPage() {
        final var saved = updatePagesOfABookWith(300L, 299L);

        assertThat(saved.getProgressPage()).isEqualTo(299L);
        assertThat(saved.getBookState()).isEqualTo(CURRENTLY_READING);
    }

    @Test
    void updatePages_marksTheBookAsRead_onTheLastPage() {
        final var saved = updatePagesOfABookWith(300L, 300L);

        assertThat(saved.getProgressPage()).isEqualTo(300L);
        assertThat(saved.getBookState()).isEqualTo(READ);
    }

    @Test
    void updatePages_doesNotMarkABookWithoutAPageCountAsRead() {
        final var saved = updatePagesOfABookWith(0L, 0L);

        assertThat(saved.getBookState()).isEqualTo(CURRENTLY_READING);
    }

    @Test
    void updatePages_refusesAnEmptyPage_withAMessageForTheReader() {
        assertThatThrownBy(() -> updatePagesOfABookWith(300L, null))
                .isInstanceOf(PreconditionFailedException.class)
                .hasMessage("Enter the page you are on.");
        verify(bookProgressRepository, never()).save(any());
    }

    @Test
    void updatePages_refusesAPageOutsideTheBook_withAMessageForTheReader() {
        assertThatThrownBy(() -> updatePagesOfABookWith(300L, 301L))
                .isInstanceOf(PreconditionFailedException.class)
                .hasMessage("Enter a page between 0 and 300.");
        assertThatThrownBy(() -> updatePagesOfABookWith(300L, -1L))
                .isInstanceOf(PreconditionFailedException.class);
        verify(bookProgressRepository, never()).save(any());
    }

    @Test
    void changeState_toRead_keepsThePageTheReaderWasOn() {
        final var saved = changeStateOf(existingProgress(300L, 120L, CURRENTLY_READING), BookStateEnum.READ);

        assertThat(saved.getBookState()).isEqualTo(READ);
        assertThat(saved.getProgressPage()).isEqualTo(120L);
    }

    @Test
    void changeState_toWishlist_keepsThePageTheReaderWasOn() {
        final var saved = changeStateOf(existingProgress(300L, 120L, CURRENTLY_READING), BookStateEnum.WISHLIST);

        assertThat(saved.getBookState()).isEqualTo(WISHLIST);
        assertThat(saved.getProgressPage()).isEqualTo(120L);
    }

    @Test
    void changeState_backToCurrentlyReading_showsTheEarlierPage() {
        assertThat(changeStateOf(existingProgress(300L, 120L, READ), BookStateEnum.CURRENTLY_READING).getProgressPage())
                .isEqualTo(120L);
        assertThat(changeStateOf(existingProgress(300L, 120L, WISHLIST), BookStateEnum.CURRENTLY_READING).getProgressPage())
                .isEqualTo(120L);
    }

    @Test
    void changeState_toCurrentlyReading_startsFromZero_whenTheBookWasAddedStraightAsRead() {
        final var saved = changeStateOf(existingProgress(300L, null, READ), BookStateEnum.CURRENTLY_READING);

        assertThat(saved.getBookState()).isEqualTo(CURRENTLY_READING);
        assertThat(saved.getProgressPage()).isZero();
    }

    @Test
    void changeState_toCurrentlyReading_startsFromZero_whenTheBookHadBeenReadToTheLastPage() {
        assertThat(changeStateOf(existingProgress(300L, 300L, READ), BookStateEnum.CURRENTLY_READING).getProgressPage())
                .isZero();
    }

    @Test
    void changeState_createsTheShelfEntry_forABookTheReaderHadNotTracked() {
        final var book = book(300L);
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(book));
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.empty());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(new User()));
        when(bookProgressRepository.save(any(BookProgress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = bookProgressService.changeState(USER_ID, BOOK_ID, BookStateEnum.READ);

        assertThat(saved.getBookProgressKey()).isEqualTo(KEY);
        assertThat(saved.getBook()).isSameAs(book);
        assertThat(saved.getBookState()).isEqualTo(READ);
        assertThat(saved.getProgressPage()).isNull();
    }

    @Test
    void resetProgress_clearsTheShelfAndThePage() {
        final var progress = existingProgress(300L, 120L, CURRENTLY_READING);
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(progress));

        bookProgressService.resetProgress(USER_ID, BOOK_ID);

        assertThat(progress.getBookState()).isNull();
        assertThat(progress.getProgressPage()).isNull();
        verify(bookProgressRepository).save(progress);
    }

    @Test
    void getBookState_isTheShelfTheBookIsOn() {
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(existingProgress(300L, 120L, WISHLIST)));

        assertThat(bookProgressService.getBookState(USER_ID, BOOK_ID)).isEqualTo(BookStateEnum.WISHLIST);
    }

    @Test
    void getBookState_isNone_forABookTheReaderHasNotTracked() {
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.empty());

        assertThat(bookProgressService.getBookState(USER_ID, BOOK_ID)).isEqualTo(BookStateEnum.NONE);
    }

    @Test
    void percentRead_ofOneBook_isWorkedOutFromThePageTheReaderIsOn() {
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(existingProgress(300L, 150L, CURRENTLY_READING)));

        assertThat(bookProgressService.percentRead(USER_ID, BOOK_ID)).isEqualTo(50L);
    }

    @Test
    void percentRead_ofOneBook_is100_onceTheBookIsRead_whateverPageWasSaved() {
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(existingProgress(300L, null, READ)));

        assertThat(bookProgressService.percentRead(USER_ID, BOOK_ID)).isEqualTo(100L);
    }

    @Test
    void percentRead_ofOneBook_isZero_forABookTheReaderHasNotTracked() {
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.empty());

        assertThat(bookProgressService.percentRead(USER_ID, BOOK_ID)).isZero();
    }

    @Test
    void removeFromWishlist_deletesTheReadersShelfEntry() {
        final var progress = existingProgress(300L, null, WISHLIST);
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(progress));

        bookProgressService.removeFromWishlist(USER_ID, BOOK_ID);

        verify(bookProgressRepository).delete(progress);
    }

    @Test
    void removeFromWishlist_leavesABookOnAnotherShelfAlone() {
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(existingProgress(300L, 120L, CURRENTLY_READING)));

        bookProgressService.removeFromWishlist(USER_ID, BOOK_ID);

        verify(bookProgressRepository, never()).delete(any());
    }

    @Test
    void updatePages_acceptsOnlyPageZero_forABookWithoutAPageCount() {
        assertThat(updatePagesOfABookWith(null, 0L).getBookState()).isEqualTo(CURRENTLY_READING);
        assertThatThrownBy(() -> updatePagesOfABookWith(null, 5L))
                .isInstanceOf(PreconditionFailedException.class)
                .hasMessage("Enter a page between 0 and 0.");
    }

    @Test
    void updatePages_failsForABookThatDoesNotExist() {
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookProgressService.updatePages(USER_ID, BOOK_ID, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(bookProgressRepository, never()).save(any());
    }

    @Test
    void updatePages_failsForAUserThatDoesNotExist() {
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(book(300L)));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookProgressService.updatePages(USER_ID, BOOK_ID, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(bookProgressRepository, never()).save(any());
    }

    @Test
    void changeState_failsForAUserThatDoesNotExist_whenTheBookIsNotTrackedYet() {
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(book(300L)));
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.empty());
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookProgressService.changeState(USER_ID, BOOK_ID, BookStateEnum.READ))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(bookProgressRepository, never()).save(any());
    }

    private BookProgress changeStateOf(BookProgress existing, BookStateEnum newState) {
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(existing.getBook()));
        when(bookProgressRepository.findById(KEY)).thenReturn(Optional.of(existing));
        when(bookProgressRepository.save(any(BookProgress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        return bookProgressService.changeState(USER_ID, BOOK_ID, newState);
    }

    private static BookProgress existingProgress(Long totalPages, Long pagesRead, Integer state) {
        return BookProgress.builder()
                .bookProgressKey(KEY)
                .book(book(totalPages))
                .progressPage(pagesRead)
                .bookState(state)
                .build();
    }

    private static Book book(Long totalPages) {
        final var book = new Book();
        book.setId(BOOK_ID);
        book.setPages(totalPages);
        return book;
    }

    private BookProgress updatePagesOfABookWith(Long totalPages, Long pagesRead) {
        final var book = new Book();
        book.setId(BOOK_ID);
        book.setPages(totalPages);
        lenient().when(userRepository.findById(USER_ID)).thenReturn(Optional.of(new User()));
        lenient().when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(book));
        lenient().when(bookProgressRepository.save(any(BookProgress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        return bookProgressService.updatePages(USER_ID, BOOK_ID, pagesRead);
    }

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
