package com.library.api;

import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Member;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request and response shapes of the REST API.
 * Responses are separate records so the JSON contract does not depend on the domain classes.
 */
final class Dtos {
    private Dtos() { }

    record AddBookRequest(String title, String isbn, Integer categoryId, Integer copies) { }

    record RegisterMemberRequest(String name, String email, String type) { }

    record BorrowRequest(Integer memberId, Integer bookId) { }

    record BookResponse(int id, String title, String isbn, int categoryId, int totalCopies, int availableCopies) {
        static BookResponse of(Book b) {
            return new BookResponse(b.getId(), b.getTitle(), b.getIsbn(), b.getCategoryId(),
                    b.getTotalCopies(), b.getAvailableCopies());
        }
    }

    record MemberResponse(int id, String name, String email, String type, int maxBooks, int loanDays,
                          LocalDate joinedDate) {
        static MemberResponse of(Member m) {
            return new MemberResponse(m.getId(), m.getName(), m.getEmail(), m.getType(),
                    m.getMaxBooks(), m.getLoanDays(), m.getJoinedDate());
        }
    }

    record LoanResponse(int id, int bookId, int memberId, LocalDate borrowDate, LocalDate dueDate,
                        LocalDate returnDate, BigDecimal fineAmount) {
        static LoanResponse of(Loan l) {
            return new LoanResponse(l.getId(), l.getBookId(), l.getMemberId(), l.getBorrowDate(),
                    l.getDueDate(), l.getReturnDate(), l.getFineAmount());
        }
    }

    record ErrorResponse(String error) { }
}
