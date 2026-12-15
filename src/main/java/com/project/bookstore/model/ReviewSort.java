package com.project.bookstore.model;

import lombok.Getter;

import java.util.Arrays;

/**
 * The orders a book's reviews can be listed in, as offered by the "Sort" menu on the book page.
 * {@code urlValue} is how the order is written in the URL (e.g. {@code ?reviewSort=lowest}).
 */
@Getter
public enum ReviewSort {
    NEWEST("newest", "Newest"),
    OLDEST("oldest", "Oldest"),
    HIGHEST("highest", "Highest rating"),
    LOWEST("lowest", "Lowest rating");

    private final String urlValue;
    private final String label;

    ReviewSort(String urlValue, String label) {
        this.urlValue = urlValue;
        this.label = label;
    }

    /** The order a URL asks for; newest first when it asks for none or for one that does not exist. */
    public static ReviewSort fromParam(String param) {
        return Arrays.stream(values())
                .filter(sort -> sort.urlValue.equalsIgnoreCase(param == null ? "" : param.trim()))
                .findFirst()
                .orElse(NEWEST);
    }
}
