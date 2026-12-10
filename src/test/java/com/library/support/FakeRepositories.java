package com.library.support;

import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Member;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory repositories for unit tests: no MySQL needed. Possible because services depend on interfaces (DIP). */
public final class FakeRepositories {
    private FakeRepositories() { }

    public static class FakeBookRepository implements BookRepository {
        final Map<Integer, Book> books = new LinkedHashMap<>();
        private int nextId = 1;

        @Override public Book save(Book b) {
            Book saved = new Book(nextId++, b.getTitle(), b.getIsbn(), b.getCategoryId(),
                    b.getTotalCopies(), b.getAvailableCopies());
            books.put(saved.getId(), saved);
            return saved;
        }
        @Override public Optional<Book> findById(int id) { return Optional.ofNullable(books.get(id)); }
        @Override public List<Book> findAll() { return new ArrayList<>(books.values()); }
        @Override public List<Book> findByTitleContaining(String k) {
            return books.values().stream()
                    .filter(b -> b.getTitle().toLowerCase().contains(k.toLowerCase())).toList();
        }
        @Override public boolean existsByIsbn(String isbn) {
            return books.values().stream().anyMatch(b -> b.getIsbn().equals(isbn));
        }
        public void setAvailable(int bookId, int available) {
            Book b = books.get(bookId);
            books.put(bookId, new Book(b.getId(), b.getTitle(), b.getIsbn(), b.getCategoryId(),
                    b.getTotalCopies(), available));
        }
    }

    public static class FakeMemberRepository implements MemberRepository {
        final Map<Integer, Member> members = new LinkedHashMap<>();
        private int nextId = 1;

        /** Stores a member with the next id (via the factory-built object's own data). */
        public Member add(Member m) { return store(m); }
        private Member store(Member m) { members.put(m.getId(), m); return m; }

        @Override public Member save(Member m) {
            // Members are immutable; tests that need an id build the Member with it, so saving keeps the object.
            Member withId = m.getId() == 0 ? rebuild(m) : m;
            return store(withId);
        }
        private Member rebuild(Member m) {
            Member copy = m instanceof com.library.domain.Teacher
                    ? new com.library.domain.Teacher(nextId++, m.getName(), m.getEmail(), m.getJoinedDate())
                    : new com.library.domain.Student(nextId++, m.getName(), m.getEmail(), m.getJoinedDate());
            return copy;
        }
        @Override public Optional<Member> findById(int id) { return Optional.ofNullable(members.get(id)); }
        @Override public List<Member> findAll() { return new ArrayList<>(members.values()); }
        @Override public boolean existsByEmail(String e) {
            return members.values().stream().anyMatch(m -> m.getEmail().equalsIgnoreCase(e));
        }
    }

    public static class FakeLoanRepository implements LoanRepository {
        final Map<Integer, Loan> loans = new LinkedHashMap<>();
        private final FakeBookRepository books;
        private int nextId = 1;
        public int saveBorrowCalls;
        /** The limit the service passed to the last saveBorrow call. */
        public int lastMaxActiveLoans;

        public FakeLoanRepository(FakeBookRepository books) { this.books = books; }

        /** Adds an existing loan without touching stock (test setup). */
        public Loan add(Loan l) { loans.put(l.getId(), l); return l; }

        @Override public Loan saveBorrow(Loan l, int maxActiveLoans) {
            saveBorrowCalls++;
            lastMaxActiveLoans = maxActiveLoans;
            if (findActiveByMemberId(l.getMemberId()).size() >= maxActiveLoans) {
                throw new com.library.exception.BorrowLimitExceededException("limit " + maxActiveLoans);
            }
            Loan saved = new Loan(nextId++, l.getBookId(), l.getMemberId(), l.getBorrowDate(), l.getDueDate());
            loans.put(saved.getId(), saved);
            int avail = books.books.get(l.getBookId()).getAvailableCopies();
            books.setAvailable(l.getBookId(), avail - 1);
            return saved;
        }
        @Override public void saveReturn(Loan l) {
            loans.put(l.getId(), l);
            int avail = books.books.get(l.getBookId()).getAvailableCopies();
            books.setAvailable(l.getBookId(), avail + 1);
        }
        @Override public Optional<Loan> findById(int id) { return Optional.ofNullable(loans.get(id)); }
        @Override public List<Loan> findActiveByMemberId(int memberId) {
            return loans.values().stream().filter(l -> l.getMemberId() == memberId && !l.isReturned()).toList();
        }
        @Override public List<Loan> findOverdue(LocalDate today) {
            return loans.values().stream().filter(l -> l.isOverdue(today)).toList();
        }
    }
}
