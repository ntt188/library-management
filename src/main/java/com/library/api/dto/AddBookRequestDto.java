package com.library.api.dto;

/** Body of POST /api/books. Fields are boxed so a missing field can be told apart from 0. */
public record AddBookRequestDto(String title, String isbn, Integer categoryId, Integer copies) { }
