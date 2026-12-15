package com.project.bookstore.UTs.feedbackUT;

import com.project.bookstore.model.ReviewSort;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test for {@link ReviewSort}: how the {@code reviewSort} URL value is read.
 * The values are asserted as bare strings because they are part of the page's URLs.
 */
class ReviewSortUnitTest {

    @Test
    void fromParam_readsEveryOrder() {
        assertThat(ReviewSort.fromParam("newest")).isEqualTo(ReviewSort.NEWEST);
        assertThat(ReviewSort.fromParam("oldest")).isEqualTo(ReviewSort.OLDEST);
        assertThat(ReviewSort.fromParam("highest")).isEqualTo(ReviewSort.HIGHEST);
        assertThat(ReviewSort.fromParam("lowest")).isEqualTo(ReviewSort.LOWEST);
    }

    @Test
    void fromParam_ignoresCaseAndSpaces() {
        assertThat(ReviewSort.fromParam(" Lowest ")).isEqualTo(ReviewSort.LOWEST);
    }

    @Test
    void fromParam_isNewest_whenNoOrOnlyAnUnknownOrderIsGiven() {
        assertThat(ReviewSort.fromParam(null)).isEqualTo(ReviewSort.NEWEST);
        assertThat(ReviewSort.fromParam("")).isEqualTo(ReviewSort.NEWEST);
        assertThat(ReviewSort.fromParam("random")).isEqualTo(ReviewSort.NEWEST);
    }
}
