# Architecture – Library Management System

## 1. Layered Architecture

```
┌──────────────────────────────┐
│  app        (Console UI)     │  reads input, prints output
└──────────────┬───────────────┘
               │ calls
┌──────────────▼───────────────┐
│  service    (Business rules) │  BookService, MemberService, BorrowService
└───────┬──────────────┬───────┘
        │ uses         │ uses
┌───────▼──────┐  ┌────▼─────────────────────┐
│  domain      │  │ repository (interfaces)  │
│  Book,       │◄─┤ BookRepository, ...      │
│  Member,Loan │  └────▲─────────────────────┘
└──────────────┘       │ implements
                ┌──────┴───────────────┐
                │ repository.jdbc      │  SQL + JDBC → MySQL
                └──────────────────────┘

Supporting packages: strategy, factory (Task 05), exception (Task 03), util (DB connection)
```

## 2. Package responsibilities

| Package | Responsibility | May depend on |
|---|---|---|
| `Main` (root package) | Composition root: creates and wires all objects | everything |
| `app` | Console menu, input/output | `service` (interfaces), `domain`, `exception` |
| `service` | Service interfaces; `service.impl` holds the implementations with business rules | `domain`, `repository` (interfaces), `exception`, `factory` |
| `domain` | Entities | nothing in this project |
| `repository` | Interfaces for data access | `domain` |
| `repository.jdbc` | JDBC/SQL implementations | `repository`, `domain`, `util`, `factory` |
| `strategy` | Fine calculation rules (Strategy pattern) | nothing in this project |
| `factory` | Creates `Member` and finds `FineStrategy` by type | `domain`, `strategy`, `exception` |
| `exception` | Custom business exceptions | nothing |
| `util` | DB connection, config loading | nothing |

## 3. Dependency rules (checked in Task 01)
1. `domain` imports nothing from other project packages.
2. `service` and `app` never import `repository.jdbc` (no SQL outside the JDBC package). Only `Main` (composition root) knows the JDBC classes.
3. `app` contains no business rules; `service` contains no SQL or `System.out`.
4. Dependencies point one way: `app → service → repository (interface) ← repository.jdbc`.

Rule 2 and the interface-based design let us swap the database or fake the repository in tests without touching `service`.

## 4. Main workflow: borrow a book
1. `app` reads `memberId`, `bookId` and calls `BorrowService.borrowBook`.
2. `service` loads Member and Book via repository interfaces, checks rules (copies available, borrow limit), creates a `Loan`, decreases available copies, saves both.
3. `repository.jdbc` runs the SQL.
4. `app` prints the result or the error message.

*(Steps 2–3 are implemented in Task 03; Task 01 defines the structure and contracts only.)*

## 5. Design decisions
- **JDBC without framework:** simple for a beginner and shows SQL/database skills directly.
- **Repository interfaces:** keeps the service layer independent of MySQL; also makes unit testing (Task 06) possible.
- **No DTO/Controller/Spring layers:** unnecessary for a console MVP.
- **Domain classes are skeletons:** `Book`, `Member`, `Loan` only hold data now; richer behaviour (inheritance, rules) comes in Task 03.

## 6. Changes made in Task 03 (after Task 01)
- `Main` moved from `app` to the root package `com.library` so that rule 2 stays true for `app`.
- Service implementations placed in `service.impl`; interfaces stay in `service`.
- `BookService.addBook` now takes `categoryId`; `MemberService.registerMember` takes a member `type`.
- `LoanRepository` replaced `save/update` with `saveBorrow` and `saveReturn`: each inserts/updates the loan **and** changes `book.available_copies` in one database transaction, so stock and loans cannot get out of sync.
- `Clock` is injected into services so dates can be controlled in tests (Task 06).

## 7. Changes made in Task 05
- New `strategy` package (`FineStrategy` + per-member-type rules) and `factory` package (`MemberFactory`, `FineStrategyFactory`). See `docs/DESIGN_PATTERNS.md`.
- `BorrowServiceImpl` and `MemberServiceImpl` take the factories by constructor; `JdbcMemberRepository` takes `MemberFactory`. `Main` registers the types.
- The two `switch (type)` blocks and the `FINE_PER_DAY` constant are removed.

## 8. DTOs (added with the REST API)
DTOs (Data Transfer Objects) are the objects that carry exactly the JSON that enters and leaves the system. They are in `com.library.api.dto`: three request DTOs (`AddBookRequestDto`, `RegisterMemberRequestDto`, `BorrowRequestDto`), three response DTOs (`BookResponseDto`, `MemberResponseDto`, `LoanResponseDto`) and `ErrorResponseDto`.

**Why only at the API boundary, not between service and app:**
- The outside world (JSON clients) is the only place where the shape must stay stable and must not expose domain internals, so that is where DTOs are used. A response DTO can add or hide a field without changing `Book`, `Member` or `Loan`.
- Inside the application, services return domain objects. `Book`, `Member` and `Loan` are immutable and hold nothing that must be hidden, so DTOs between service and console would add about seven classes plus mapping code and solve no concrete problem at this size.

**Trade-off:** the console (`app`) and the API both know the domain classes. If the domain changes, both must be checked; only the API is protected by DTOs. For a larger project, DTOs per layer (or per use case) would be worth the extra code.
