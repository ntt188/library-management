# SOLID Review (Task 04)

Paths are relative to `src/main/java/com/library/`. Line numbers are from the commit of Task 04.
Evidence of the refactor: `evidence/task-04/refactor.diff`, `refactor-diffstat.txt`, `behaviour-comparison.txt`.

Principle status: **Refactored** = changed in Task 04 · **Already met** = true in Task 03 code, kept · **Partly met** = known gap, planned fix.

| Principle | Status | Where in the code | What it shows |
|---|---|---|---|
| **S** – Single Responsibility | Refactored | `app/ConsoleIO.java:8` and `app/ConsoleMenu.java:17` | Before, `ConsoleMenu` did menu dispatch **and** reading/printing/number parsing. Now `ConsoleIO` only talks to the console; `ConsoleMenu` only maps choices to actions. |
| **S** | Refactored | `domain/Member.java:32` `hasReachedLimit`, `:37` `dueDateFrom`; used in `service/impl/BorrowServiceImpl.java:49,56` | Borrowing limit and due date are rules **about a member type**, so they live in `Member`. The service no longer reads `getMaxBooks()` / `getLoanDays()` and does the arithmetic itself. |
| **O** – Open/Closed | Already met | `app/ConsoleMenu.java:33` (`items.put(...)`), `run()` at `:43` | A new menu entry is one added line; `run()` is not modified. |
| **O** | Already met | `domain/Member.java:9` (abstract), `Student.java`, `Teacher.java` | New member rules for the *service* are added by writing a new subclass; `BorrowServiceImpl` does not change. |
| **O** | ~~Partly met~~ → **Fixed in Task 05** (see `docs/DESIGN_PATTERNS.md`) | `service/impl/MemberServiceImpl.java:34` and `repository/jdbc/JdbcMemberRepository.java:99` (`switch` on type); `service/impl/BorrowServiceImpl.java:23` (`FINE_PER_DAY` constant) | Adding a third member type or a new fine rule still means editing these places. **Planned fix in Task 05:** Factory for creating members, Strategy for fines. Not done now to avoid mixing Task 04 and Task 05. |
| **L** – Liskov Substitution | Already met (not yet tested) | `domain/Member.java:26` abstract `getMaxBooks`; `Student.java:12`, `Teacher.java:12` | `BorrowServiceImpl` only uses the `Member` type. A `Student` or `Teacher` can be passed anywhere a `Member` is expected and the borrow flow behaves correctly (seen in the demo with a student and the seed teacher). Contract: `getMaxBooks() > 0`, `getLoanDays() > 0`. **Task 06** will add a test that checks this for every subclass. |
| **I** – Interface Segregation | Already met, no change | `repository/BookRepository.java:8` (5 methods), `MemberRepository.java:8` (4), `LoanRepository.java:9` (5), `service/BookService.java:7` (3), `MemberService.java:7` (2), `BorrowService.java:7` (3) | Interfaces are small and every client uses all methods of the interface it depends on. I looked for a "fat" interface to split and found none, so I did not split anything just to show ISP. |
| **D** – Dependency Inversion | Refactored | `util/ConnectionProvider.java:10`, `util/DatabaseConnection.java:12`; `repository/jdbc/JdbcLoanRepository.java:24`, `JdbcBookRepository.java:20` | Before, JDBC repositories depended on the concrete `DatabaseConnection`. Now they depend on the `ConnectionProvider` interface; `DatabaseConnection` implements it. |
| **D** | Already met | `service/impl/BorrowServiceImpl.java:28-30` (repository interfaces + `Clock`), `Main.java:36` (wiring) | Services depend on repository interfaces, never on JDBC classes; only `Main` (composition root) creates concrete objects. Confirmed by `evidence/task-03/dependency-check.txt` and re-run in Task 04. |

## Update after Task 05
The OCP gap below was closed in Task 05: the two `switch` blocks and `FINE_PER_DAY` are gone (Strategy + Factory). Line numbers in the table refer to the Task 04 commit.

## What did **not** change (verified)
Running the same input file against the same seed data before and after the refactor gives an identical 89-line transcript (`evidence/task-04/behaviour-comparison.txt`). `mvn test` still passes (only the smoke test exists until Task 06).

## Honest limits
- The refactor is small on purpose: the Task 03 code was already fairly clean. Changes were made only where there was a real problem (mixed responsibilities in `ConsoleMenu`, rule logic in the wrong class, a concrete dependency in repositories).
- No automated test proves behaviour yet; the "before = after" proof is a demo comparison. Unit tests come in Task 06.
- OCP is only partly met until Task 05.
