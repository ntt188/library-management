package com.library.app;

import com.library.domain.Loan;
import com.library.domain.Member;
import com.library.exception.LibraryException;
import com.library.service.BookService;
import com.library.service.BorrowService;
import com.library.service.MemberService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu: shows the options and dispatches to the matching action.
 * Adding a menu entry means adding one line in the constructor; run() does not change (Open/Closed).
 */
public class ConsoleMenu {
    /** One menu entry: its label and the action to run. */
    private record Item(String label, Runnable action) { }

    private final BookService bookService;
    private final MemberService memberService;
    private final BorrowService borrowService;
    private final ConsoleIO io;
    private final Map<Integer, Item> items = new LinkedHashMap<>();

    public ConsoleMenu(BookService bookService, MemberService memberService, BorrowService borrowService,
                       ConsoleIO io) {
        this.bookService = bookService;
        this.memberService = memberService;
        this.borrowService = borrowService;
        this.io = io;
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
        io.println("=== Library Management System ===");
        while (true) {
            printMenu();
            String line = io.readLine("Choose: ");
            if (line == null || line.trim().equals("0")) {
                io.println("Goodbye!");
                return;
            }
            Item item = parseChoice(line);
            if (item == null) {
                io.println("Invalid choice, please enter a number from the menu.");
                continue;
            }
            try {
                item.action().run();
            } catch (LibraryException e) {
                io.println("Error: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        io.println("");
        items.forEach((key, item) -> io.println(key + ". " + item.label()));
        io.println("0. Exit");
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
        printAll(bookService.searchByTitle(io.readLine("Title keyword: ")));
    }

    private void addBook() {
        String title = io.readLine("Title: ");
        String isbn = io.readLine("ISBN: ");
        int categoryId = io.readInt("Category id (1=Programming, 2=Database, 3=Software Engineering): ");
        int copies = io.readInt("Number of copies: ");
        io.println("Added: " + bookService.addBook(title, isbn, categoryId, copies));
    }

    private void listMembers() {
        printAll(memberService.listAll());
    }

    private void registerMember() {
        String name = io.readLine("Name: ");
        String email = io.readLine("Email: ");
        String type = io.readLine("Type (STUDENT/TEACHER): ");
        Member member = memberService.registerMember(name, email, type);
        io.println("Registered: " + member);
    }

    private void borrowBook() {
        int memberId = io.readInt("Member id: ");
        int bookId = io.readInt("Book id: ");
        io.println("Borrowed: " + borrowService.borrowBook(memberId, bookId));
    }

    private void returnBook() {
        Loan loan = borrowService.returnBook(io.readInt("Loan id: "));
        io.println("Returned: " + loan);
        if (loan.getFineAmount().signum() > 0) {
            io.println("Fine to pay: " + loan.getFineAmount().toPlainString() + " VND");
        }
    }

    private void listOverdue() {
        List<Loan> overdue = borrowService.listOverdueLoans();
        if (overdue.isEmpty()) {
            io.println("No overdue loans.");
        }
        printAll(overdue);
    }

    private <T> void printAll(List<T> list) {
        if (list.isEmpty()) {
            io.println("(nothing found)");
        }
        list.forEach(item -> io.println("  " + item));
    }
}
