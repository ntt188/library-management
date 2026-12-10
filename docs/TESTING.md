# Testing (Task 06)

Run: `mvn test` (JUnit 5, no database needed). Result of the recorded run: **69 tests, 0 failures** (`evidence/task-06/mvn-test-output.txt`).

## Approach
- **Unit tests, no MySQL:** services depend on repository interfaces, so tests use in-memory fakes (`src/test/java/com/library/support/FakeRepositories.java`). No Mockito, to keep it simple.
- **Fixed `Clock`:** `Clock.fixed(2026-12-08)` is injected into the services, so due dates and fines are repeatable.
- **Positive and negative cases:** each rule has a "works" test and a "rejected" test (blank input, duplicate, limit exceeded, no copy, already returned, unknown id).
- **Naming:** `method_condition_expectedResult`.

## What is covered
| Test class | Tests | Checks |
|---|---|---|
| `domain/MemberTest` | 11 | **LSP**: for every `Member` subclass, limits > 0, limit reached exactly at max, due date = borrow + loan days; plus student 3/14, teacher 5/30, month/year boundary |
| `domain/BookTest` | 6 | validation, trimming, availability |
| `domain/LoanTest` | 8 | overdue on/after due date, days overdue, returned loan, double return, due < borrow |
| `strategy/FineStrategyTest` | 9 | student 1000/day, teacher 500/day, 0 and negative days, negative rate rejected, custom rule |
| `factory/FactoryTest` | 5 | right subclass, case-insensitive, unknown/null type, strategy per type |
| `service/BorrowServiceTest` | 13 | borrow rules (due date, stock, limits 3/5, no copy, unknown ids), return (on time, student 14000, teacher 7000, twice, unknown), overdue list |
| `service/MemberServiceTest` | 10 | register student/teacher, blank name, bad email, duplicate email, unknown type |
| `service/BookServiceTest` | 7 | add, blank fields, zero copies, duplicate ISBN, search |

## Are the tests meaningful? (mutation check)
I broke production code on purpose three times (`evidence/task-06/mutation-check.txt`): off-by-one in the borrow limit (4 tests failed), teacher rate 500→1000 (4 failed), due date ignoring loan days (5 failed). After restoring the code all 69 pass again.

## Honest limits
- **Not tested:** JDBC repositories and SQL (they need a real database), the console menu (`ConsoleMenu`/`ConsoleIO`), `Main`. These were checked by the demo runs in Task 03–05, not by automated tests.
- **Fakes are not the database:** the real transaction (commit/rollback, `available_copies > 0` guard) and concurrency are **not** tested.
- **Coverage:** measured with JaCoCo since Task 09 (see "Coverage" below). It is a measurement only; no minimum is enforced and the number was not tuned.
- The mutation check was manual (3 mutations), not an automated tool such as PIT.


## Later additions (Tasks 07-09)
After this document was written the project gained `ApiServerTest` (19 tests), `ApiSecurityTest` (15) and one more `BorrowServiceTest` case, so `mvn test` now runs **104 tests**. Performance and concurrency probes are hand-run scripts, not part of `mvn test` (see `docs/PERFORMANCE.md`). The limit "no concurrency tests" below still holds for automated tests.

## Coverage (JaCoCo 0.8.12, added after Task 09)
`mvn test` now also writes `target/site/jacoco/index.html`. Result with all 104 tests (`evidence/coverage/`): **47.7% of lines (316 of 663), 48.7% of instructions, 64.3% of branches.**
| Package | Lines |
|---|---|
| `service.impl`, `factory`, `strategy` | 100% |
| `api` | 97.1% (134/138) |
| `domain` | 93.8% (75/80) |
| `exception` | 80.0% |
| `com.library` (`Main`, `ApiMain`), `app` (`ConsoleMenu`, `ConsoleIO`), `repository.jdbc`, `util` | **0%** |

The low total is real, not a measurement problem: the business logic and the API are well covered, while everything that needs MySQL or a console (JDBC repositories 177 lines, console menu 93, `Main` classes 49, `DatabaseConnection` 15) has **no automated test**. Those parts were checked by hand-run demos and probes only. Line coverage says a line ran, not that it was checked well; the mutation checks are the better evidence for the tested parts.

### Update (JDBC integration tests)
`JdbcRepositoryIntegrationTest` (11 tests, database `library_test`) now covers JDBC, SQL constraints, transaction behaviour and real concurrency. `mvn test` runs **115 tests**, line coverage is **70.9%** (`repository.jdbc` 84.7%). The statement above that JDBC is untested is therefore out of date; see `docs/TEST_STRATEGY.md`.
