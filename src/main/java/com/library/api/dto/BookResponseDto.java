package com.library.api.dto;

import com.library.domain.Book;

/** JSON shape of a book. Separate from the domain class, so the API does not change when Book changes. */
public record BookResponseDto(int id, String title, String isbn, int categoryId, int totalCopies,
                              int availableCopies) {
    public static BookResponseDto of(Book b) {
        return new BookResponseDto(b.getId(), b.getTitle(), b.getIsbn(), b.getCategoryId(),
                b.getTotalCopies(), b.getAvailableCopies());
    }
}
