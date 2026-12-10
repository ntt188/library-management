package com.library.api.dto;

/** Body of POST /api/loans. */
public record BorrowRequestDto(Integer memberId, Integer bookId) { }
