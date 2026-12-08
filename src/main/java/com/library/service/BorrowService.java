package com.library.service;

import com.library.domain.Loan;
import java.util.List;

/** Borrow / return workflow. */
public interface BorrowService {
    Loan borrowBook(int memberId, int bookId);
    Loan returnBook(int loanId);
    List<Loan> listOverdueLoans();
}
