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
import com.library.factory.FineStrategyFactory;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.service.BorrowService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class BorrowServiceImpl implements BorrowService {
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final FineStrategyFactory fineStrategies;
    private final Clock clock;

    public BorrowServiceImpl(BookRepository bookRepository, MemberRepository memberRepository,
                             LoanRepository loanRepository, FineStrategyFactory fineStrategies, Clock clock) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.fineStrategies = fineStrategies;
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
        if (member.hasReachedLimit(activeLoans.size())) {
            throw new BorrowLimitExceededException(member.getName() + " already borrows "
                    + activeLoans.size() + " books (limit for " + member.getType() + " is "
                    + member.getMaxBooks() + ")");
        }

        LocalDate today = LocalDate.now(clock);
        Loan loan = new Loan(0, bookId, memberId, today, member.dueDateFrom(today));
        return loanRepository.saveBorrow(loan, member.getMaxBooks());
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
        Member member = memberRepository.findById(loan.getMemberId())
                .orElseThrow(() -> new MemberNotFoundException("Member " + loan.getMemberId() + " not found"));
        long daysLate = loan.daysOverdue(today);
        loan.markReturned(today, fineStrategies.forMemberType(member.getType()).calculate(daysLate));
        loanRepository.saveReturn(loan);
        return loan;
    }

    @Override
    public List<Loan> listOverdueLoans() {
        return loanRepository.findOverdue(LocalDate.now(clock));
    }
}
