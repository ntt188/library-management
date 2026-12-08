package com.library.app;

import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Member;
import com.library.exception.LibraryException;
import com.library.service.BookService;
import com.library.service.BorrowService;
import com.library.service.MemberService;
import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/** Console UI: reads input, calls services, prints results. Contains no business rules. */
public class ConsoleMenu {
    /** One menu entry: its label and the action to run. */
    private record Item(String label, Runnable action) { }

    private final BookService bookService;
    private final MemberService memberService;
    private final BorrowService borrowService;
    private final Scanner in;
    private final PrintStream out;
    private final boolean echoInput;
    private final Map<Integer, Item> items = new LinkedHashMap<>();

    public ConsoleMenu(BookService bookService, MemberService memberService, BorrowService borrowService,
                       Scanner in, PrintStream out, boolean echoInput) {
        this.bookService = bookService;
        this.memberService = memberService;
        this.borrowService = borrowService;
        this.in = in;
        this.out = out;
        this.echoInput = echoInput;
        items.put(1, new Item("List all books", this::listBooks));
        items.put(2, new Item("Search books by title", this::searchBooks));
        items.put(3, new Item("Add a book", this::addBook));
        items.put(4, new Item("List members", this::listMembers));
        items.put(5, new Item("Register a member", this::registerMember));
        items.put(6, new Item("Borrow a book", this::borrowBook));
        items.put(7, new Item("Return a book", this::returnBook));
        items.put(8, new Item("List overdue loans", this::listOverdue));
    }

    public void run() {
        out.println("=== Library Management System ===");
        while (true) {
            printMenu();
            String line = readLine("Choose: ");
            if (line == null || line.trim().equals("0")) {
                out.println("Goodbye!");
                return;
            }
            Item item = parseChoice(line);
            if (item == null) {
                out.println("Invalid choice, please enter a number from the menu.");
                continue;
            }
            try {
                item.action().run();
            } catch (LibraryException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        out.println();
        items.forEach((key, item) -> out.println(key + ". " + item.label()));
        out.println("0. Exit");
    }

    private Item parseChoice(String line) {
        try {
            return items.get(Integer.parseInt(line.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void listBooks() {
        printAll(bookService.listAll());
    }

    private void searchBooks() {
        printAll(bookService.searchByTitle(readLine("Title keyword: ")));
    }

    private void addBook() {
        String title = readLine("Title: ");
        String isbn = readLine("ISBN: ");
        int categoryId = readInt("Category id (1=Programming, 2=Database, 3=Software Engineering): ");
        int copies = readInt("Number of copies: ");
        out.println("Added: " + bookService.addBook(title, isbn, categoryId, copies));
    }

    private void listMembers() {
        printAll(memberService.listAll());
    }

    private void registerMember() {
        String name = readLine("Name: ");
        String email = readLine("Email: ");
        String type = readLine("Type (STUDENT/TEACHER): ");
        Member member = memberService.registerMember(name, email, type);
        out.println("Registered: " + member);
    }

    private void borrowBook() {
        int memberId = readInt("Member id: ");
        int bookId = readInt("Book id: ");
        out.println("Borrowed: " + borrowService.borrowBook(memberId, bookId));
    }

    private void returnBook() {
        Loan loan = borrowService.returnBook(readInt("Loan id: "));
        out.println("Returned: " + loan);
        if (loan.getFineAmount().signum() > 0) {
            out.println("Fine to pay: " + loan.getFineAmount().toPlainString() + " VND");
        }
    }

    private void listOverdue() {
        List<Loan> overdue = borrowService.listOverdueLoans();
        if (overdue.isEmpty()) {
            out.println("No overdue loans.");
        }
        printAll(overdue);
    }

    private <T> void printAll(List<T> list) {
        if (list.isEmpty()) {
            out.println("(nothing found)");
        }
        list.forEach(item -> out.println("  " + item));
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        String line = in.hasNextLine() ? in.nextLine() : null;
        if (echoInput && line != null) {
            out.println(line); // input comes from a file/pipe: show it so the transcript is readable
        }
        return line;
    }

    /** Keeps asking until the user types a whole number. */
    private int readInt(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (line == null) {
                throw new LibraryException("Input ended unexpectedly");
            }
            try {
                return Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                out.println("Please enter a whole number.");
            }
        }
    }
}
