package com.library.service.impl;

import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Member;
import com.library.exception.BookNotAvailableException;
import com.library.exception.BookNotFoundException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.LoanAlreadyReturnedException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.MemberNotFoundException;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.service.BorrowService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class BorrowServiceImpl implements BorrowService {
    /** Fine per overdue day (VND). Task 05 replaces this constant with a Strategy per member type. */
    private static final BigDecimal FINE_PER_DAY = new BigDecimal("1000");

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final Clock clock;

    public BorrowServiceImpl(BookRepository bookRepository, MemberRepository memberRepository,
                             LoanRepository loanRepository, Clock clock) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.clock = clock;
    }

    @Override
    public Loan borrowBook(int memberId, int bookId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException("Member " + memberId + " not found"));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BookNotFoundException("Book " + bookId + " not found"));

        if (!book.isAvailable()) {
            throw new BookNotAvailableException("No copy of \"" + book.getTitle() + "\" is available");
        }
        List<Loan> activeLoans = loanRepository.findActiveByMemberId(memberId);
        if (activeLoans.size() >= member.getMaxBooks()) {
            throw new BorrowLimitExceededException(member.getName() + " already borrows "
                    + activeLoans.size() + " books (limit for " + member.getType() + " is "
                    + member.getMaxBooks() + ")");
        }

        LocalDate today = LocalDate.now(clock);
        Loan loan = new Loan(0, bookId, memberId, today, today.plusDays(member.getLoanDays()));
        return loanRepository.saveBorrow(loan);
    }

    @Override
    public Loan returnBook(int loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LoanNotFoundException("Loan " + loanId + " not found"));
        if (loan.isReturned()) {
            throw new LoanAlreadyReturnedException("Loan " + loanId + " was already returned on "
                    + loan.getReturnDate());
        }
        LocalDate today = LocalDate.now(clock);
        long daysLate = loan.daysOverdue(today);
        loan.markReturned(today, FINE_PER_DAY.multiply(BigDecimal.valueOf(daysLate)).setScale(2));
        loanRepository.saveReturn(loan);
        return loan;
    }

    @Override
    public List<Loan> listOverdueLoans() {
        return loanRepository.findOverdue(LocalDate.now(clock));
    }
}
