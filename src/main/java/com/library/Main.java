package com.library;

import com.library.app.ConsoleIO;
import com.library.app.ConsoleMenu;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.jdbc.JdbcBookRepository;
import com.library.repository.jdbc.JdbcLoanRepository;
import com.library.repository.jdbc.JdbcMemberRepository;
import com.library.service.BookService;
import com.library.service.BorrowService;
import com.library.service.MemberService;
import com.library.service.impl.BookServiceImpl;
import com.library.service.impl.BorrowServiceImpl;
import com.library.service.impl.MemberServiceImpl;
import com.library.util.DatabaseConnection;
import java.time.Clock;
import java.util.Scanner;

/**
 * Composition root: the only place that knows the concrete classes and wires them together.
 * Everything else depends on interfaces.
 */
public class Main {
    public static void main(String[] args) {
        DatabaseConnection db = new DatabaseConnection();
        Clock clock = Clock.systemDefaultZone();

        BookRepository bookRepository = new JdbcBookRepository(db);
        MemberRepository memberRepository = new JdbcMemberRepository(db);
        LoanRepository loanRepository = new JdbcLoanRepository(db);

        BookService bookService = new BookServiceImpl(bookRepository);
        MemberService memberService = new MemberServiceImpl(memberRepository, clock);
        BorrowService borrowService = new BorrowServiceImpl(bookRepository, memberRepository, loanRepository, clock);

        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleIO io = new ConsoleIO(scanner, System.out, System.console() == null);
            new ConsoleMenu(bookService, memberService, borrowService, io).run();
        }
    }
}
