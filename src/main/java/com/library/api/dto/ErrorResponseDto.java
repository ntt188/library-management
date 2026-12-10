package com.library.api.dto;

/** Every error answer is {"error": "..."}. */
public record ErrorResponseDto(String error) { }
