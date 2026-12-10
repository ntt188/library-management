package com.library.api.dto;

import com.library.domain.Member;
import java.time.LocalDate;

/** JSON shape of a member, including the rules of its type (max books, loan days). */
public record MemberResponseDto(int id, String name, String email, String type, int maxBooks, int loanDays,
                                LocalDate joinedDate) {
    public static MemberResponseDto of(Member m) {
        return new MemberResponseDto(m.getId(), m.getName(), m.getEmail(), m.getType(),
                m.getMaxBooks(), m.getLoanDays(), m.getJoinedDate());
    }
}
