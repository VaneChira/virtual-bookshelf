package com.project.bookstore.model;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum BookStateEnum {
    NONE(0, "Set Progress"),
    WISHLIST(1, "Wishlist"),
    CURRENTLY_READING(2, "Currently reading"),
    READ(3, "Read");

    private final int code;
    private final String label;

    BookStateEnum(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public boolean isReadingOrRead() {
        return this == CURRENTLY_READING || this == READ;
    }

    public static BookStateEnum fromInt(Integer code) {
        return Arrays.stream(values())
                .filter(state -> code != null && state.code == code)
                .findFirst()
                .orElse(NONE);
    }

    public static int fromEnumToInt(BookStateEnum bookStateEnum) {
        return bookStateEnum.code;
    }
}
