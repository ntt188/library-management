package com.library.api.dto;

import com.library.domain.Loan;
import java.math.BigDecimal;
import java.time.LocalDate;

/** JSON shape of a loan. returnDate is null while the book is still borrowed. */
public record LoanResponseDto(int id, int bookId, int memberId, LocalDate borrowDate, LocalDate dueDate,
                              LocalDate returnDate, BigDecimal fineAmount) {
    public static LoanResponseDto of(Loan l) {
        return new LoanResponseDto(l.getId(), l.getBookId(), l.getMemberId(), l.getBorrowDate(),
                l.getDueDate(), l.getReturnDate(), l.getFineAmount());
    }
}
