package com.library.repository;

import com.library.domain.Loan;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Data access contract for Loan. */
public interface LoanRepository {
    /**
     * Inserts the loan AND decreases the book's available copies in ONE database transaction.
     * Returns the loan with its generated id.
     */
    Loan saveBorrow(Loan loan);

    /** Saves return date and fine AND increases the book's available copies in ONE transaction. */
    void saveReturn(Loan loan);

    Optional<Loan> findById(int id);
    List<Loan> findActiveByMemberId(int memberId);
    List<Loan> findOverdue(LocalDate today);
}
