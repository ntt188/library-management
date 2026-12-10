package com.library.repository;

import com.library.domain.Loan;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Data access contract for Loan. */
public interface LoanRepository {
    /**
     * Inserts the loan AND decreases the book's available copies in ONE database transaction.
     * Inside the same transaction it also re-checks the member's limit, so two requests of the same member
     * arriving at the same moment cannot both pass the service's earlier check (a race found in Task 09).
     *
     * @param maxActiveLoans how many unreturned loans this member may have (from {@code Member.getMaxBooks()})
     * @throws com.library.exception.BorrowLimitExceededException if the member is already at the limit
     * @throws com.library.exception.BookNotAvailableException if no copy is left
     * @return the loan with its generated id
     */
    Loan saveBorrow(Loan loan, int maxActiveLoans);

    /** Saves return date and fine AND increases the book's available copies in ONE transaction. */
    void saveReturn(Loan loan);

    Optional<Loan> findById(int id);
    List<Loan> findActiveByMemberId(int memberId);
    List<Loan> findOverdue(LocalDate today);
}
