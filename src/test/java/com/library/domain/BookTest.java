package com.library.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BookTest {
    @Test
    void validBook_keepsDataAndTrimsText() {
        Book b = new Book(1, "  Clean Code ", " 123 ", 2, 3, 2);
        assertEquals("Clean Code", b.getTitle());
        assertEquals("123", b.getIsbn());
        assertTrue(b.isAvailable());
    }

    @Test
    void noAvailableCopies_isNotAvailable() {
        assertFalse(new Book(1, "T", "I", 1, 2, 0).isAvailable());
    }

    @Test
    void blankTitle_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new Book(1, " ", "I", 1, 1, 1));
    }

    @Test
    void nullIsbn_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new Book(1, "T", null, 1, 1, 1));
    }

    @Test
    void availableMoreThanTotal_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new Book(1, "T", "I", 1, 1, 2));
    }

    @Test
    void negativeCopies_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new Book(1, "T", "I", 1, -1, 0));
    }
}
