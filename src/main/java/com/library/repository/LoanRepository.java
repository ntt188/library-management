package com.library.repository;

import com.library.domain.Loan;
import java.util.List;
import java.util.Optional;

/** Data access contract for Loan. */
public interface LoanRepository {
    Loan save(Loan loan);
    Optional<Loan> findById(int id);
    List<Loan> findActiveByMemberId(int memberId);
    List<Loan> findOverdue();
    void update(Loan loan);
}
