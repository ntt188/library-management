package com.library.api.dto;

/** Body of POST /api/members. */
public record RegisterMemberRequestDto(String name, String email, String type) { }
