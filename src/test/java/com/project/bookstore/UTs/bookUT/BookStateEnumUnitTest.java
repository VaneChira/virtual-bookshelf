package com.project.bookstore.UTs.bookUT;

import com.project.bookstore.model.BookStateEnum;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test for {@link BookStateEnum}: no Spring context and no database.
 * <p>
 * This guards the int &lt;-&gt; enum mapping that BookDetailsViewController reads on
 * every book details request. The codes are asserted as bare literals on purpose:
 * {@code user_book.book_state} stores them, so 0/1/2/3 are a persisted contract, not
 * an implementation detail. Asserting them via {@code getCode()} would make the test
 * self-consistent and therefore blind — which is exactly how a renumbering of
 * CURRENTLY_READING and READ slipped through once already, since the only other
 * assertions on this mapping (BookIntegrationTest) compare a written value against
 * the same expression that wrote it.
 */
class BookStateEnumUnitTest {

    @Test
    void fromEnumToInt_returnsThePersistedCode_forEveryState() {
        assertThat(BookStateEnum.fromEnumToInt(BookStateEnum.NONE)).isEqualTo(0);
        assertThat(BookStateEnum.fromEnumToInt(BookStateEnum.WISHLIST)).isEqualTo(1);
        assertThat(BookStateEnum.fromEnumToInt(BookStateEnum.CURRENTLY_READING)).isEqualTo(2);
        assertThat(BookStateEnum.fromEnumToInt(BookStateEnum.READ)).isEqualTo(3);
    }

    @Test
    void fromInt_resolvesTheState_forEveryPersistedCode() {
        assertThat(BookStateEnum.fromInt(0)).isEqualTo(BookStateEnum.NONE);
        assertThat(BookStateEnum.fromInt(1)).isEqualTo(BookStateEnum.WISHLIST);
        assertThat(BookStateEnum.fromInt(2)).isEqualTo(BookStateEnum.CURRENTLY_READING);
        assertThat(BookStateEnum.fromInt(3)).isEqualTo(BookStateEnum.READ);
    }

    @Test
    void fromInt_returnsTheOriginalState_whenRoundTrippingEveryState() {
        for (BookStateEnum state : BookStateEnum.values()) {
            assertThat(BookStateEnum.fromInt(BookStateEnum.fromEnumToInt(state))).isEqualTo(state);
        }
    }

    /**
     * Reset progress nulls the column out (BookProgressViewController#resetProgress),
     * so null is a real stored value and has to land on NONE.
     */
    @Test
    void fromInt_fallsBackToNone_whenCodeIsNull() {
        assertThat(BookStateEnum.fromInt(null)).isEqualTo(BookStateEnum.NONE);
    }

    @Test
    void fromInt_fallsBackToNone_whenCodeIsUnknown() {
        assertThat(BookStateEnum.fromInt(99)).isEqualTo(BookStateEnum.NONE);
    }

    /**
     * These strings are rendered straight into the progress dropdown button
     * (bookdetails.html, {@code th:text="${bookState.label}"}), so they are user-visible.
     */
    @Test
    void getLabel_returnsTheTextTheProgressDropdownRenders() {
        assertThat(BookStateEnum.NONE.getLabel()).isEqualTo("Set Progress");
        assertThat(BookStateEnum.WISHLIST.getLabel()).isEqualTo("Wishlist");
        assertThat(BookStateEnum.CURRENTLY_READING.getLabel()).isEqualTo("Currently reading");
        assertThat(BookStateEnum.READ.getLabel()).isEqualTo("Read");
    }

    /**
     * Behind the "Reset progress" form ({@code th:if="${bookState.tracked}"}): any state
     * except NONE, which is also what a reset row (NULL state) reads as.
     */
    @Test
    void isTracked_isTrueForEveryStateExceptNone() {
        assertThat(BookStateEnum.NONE.isTracked()).isFalse();
        assertThat(BookStateEnum.WISHLIST.isTracked()).isTrue();
        assertThat(BookStateEnum.CURRENTLY_READING.isTracked()).isTrue();
        assertThat(BookStateEnum.READ.isTracked()).isTrue();
    }

    /** Behind the "Update progress" form ({@code th:if="${bookState.currentlyReading ...}"}). */
    @Test
    void isCurrentlyReading_isTrueOnlyForCurrentlyReading() {
        assertThat(BookStateEnum.CURRENTLY_READING.isCurrentlyReading()).isTrue();
        assertThat(BookStateEnum.NONE.isCurrentlyReading()).isFalse();
        assertThat(BookStateEnum.WISHLIST.isCurrentlyReading()).isFalse();
        assertThat(BookStateEnum.READ.isCurrentlyReading()).isFalse();
    }

    @Test
    void isReadingOrRead_isTrueForReadingAndRead_andFalseOtherwise() {
        assertThat(BookStateEnum.CURRENTLY_READING.isReadingOrRead()).isTrue();
        assertThat(BookStateEnum.READ.isReadingOrRead()).isTrue();
        assertThat(BookStateEnum.NONE.isReadingOrRead()).isFalse();
        assertThat(BookStateEnum.WISHLIST.isReadingOrRead()).isFalse();
    }
}
