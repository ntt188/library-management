# Test strategy

One page that says what is tested, at which level, how, and what is **not** tested. Details live in `TESTING.md`, `SECURITY.md`, `PERFORMANCE.md`.
Numbers: 115 automated tests (104 + 11 JDBC integration tests), all passing; line coverage 70.9% (JaCoCo, `evidence/coverage/`).

## 1. Goals
1. Business rules stay correct when code changes (borrow limits, due dates, fines).
2. The API behaves the same for good and bad input and does not leak or accept what it should not.
3. Problems that only show with real MySQL, real concurrency or large data are found, even if they are checked by hand.
4. We say clearly what is not covered, so nobody trusts a test that does not exist.

## 2. Levels
| Level | What it checks | How | Count | Runs in `mvn test` |
|---|---|---|---|---|
| Unit: domain | `Member`/`Student`/`Teacher` rules, `Book`, `Loan` validation, overdue days | JUnit 5, no I/O; parameterized LSP tests over every `Member` subclass | 25 | yes |
| Unit: strategy and factory | Fine per member type, creating the right class, unknown type rejected | JUnit 5 | 14 | yes |
| Service | Borrow, return, fines, limits, duplicates, not-found cases | Real service classes with **in-memory fake repositories** and a fixed `Clock` (2026-12-08) | 31 | yes |
| API (component) | Endpoints, status codes, JSON, errors | Real `HttpServer` on a free port and real HTTP calls; fake repositories behind it | 19 | yes |
| Security | Key, size/type/length limits, hostile text, headers, error bodies | Same HTTP setup | 15 | yes |
| Database integration | SQL, constraints, transactions, real concurrency | `JdbcRepositoryIntegrationTest`: real MySQL, separate database `library_test` (name must end in `_test`), schema re-created from `schema.sql`. Skipped, not failed, when `library_test` is missing | 11 | yes (needs `library_test`) |
| Performance | Query plans and timing, API throughput | `PerfSql.java`, `ApiLoad.java`, 500k loans | – | **no** |
| Concurrency | Last copy, member limit | `ApiLoad.java` probes on real MySQL | – | **no** |
| Static/structure | Layer rules (no JDBC in service/app, SQL only in `repository.jdbc`) | `grep` checks saved in `evidence/*/dependency-check.txt` | – | **no** |

The two missing automated levels are the same reason: they need a real database. The unit and API tests avoid MySQL on purpose (fast, repeatable, run anywhere) and can do so because services depend on interfaces.

## 3. Why these techniques
- **Fake repositories instead of Mockito:** the fakes behave like a small database (stock goes down on borrow), so tests check results, not which methods were called.
- **Fixed `Clock`:** due dates and fines are dates; a real clock would make tests change from day to day.
- **Real HTTP for the API tests:** catches routing, headers and JSON problems that calling methods directly would miss.
- **Parameterized LSP test:** a new `Member` subclass added to one list is checked against the same contract automatically.
- **Mutation checks, by hand:** deliberately break the code and confirm tests fail. Done 3 times for Task 06, 2 for Task 07, 4 for Task 08. No mutation tool (such as PIT) is used.
- **Coverage is a map, not a goal:** JaCoCo shows what no test runs. No minimum is enforced and the number was not tuned.

## 4. Risk to test map
| Risk | Covered by | Strength |
|---|---|---|
| Wrong borrow limit or due date for a member type | `MemberTest`, `BorrowServiceTest`, mutation check | strong |
| Wrong fine amount | `FineStrategyTest`, `BorrowServiceTest` (Student 14000, Teacher 7000) | strong |
| Returning twice, unknown ids, no copy left | `BorrowServiceTest`, `ApiServerTest` | strong |
| A new `Member` type breaks the contract | parameterized LSP tests | strong |
| Unauthenticated access, bad input, leaking errors | `ApiSecurityTest`, mutation check, demo on MySQL | strong for the API layer only |
| SQL injection | Code review (only `PreparedStatement`), demo on real MySQL; the repositories now also run against real MySQL in tests | medium: demo, no injection-specific automated test |
| Two borrows of the last copy | `JdbcRepositoryIntegrationTest` (20 threads, exactly 1 wins) plus the Task 09 probe | strong-medium: automated, one machine |
| Same member borrowing in parallel above the limit | Was a real bug (9 loans, limit 3), fixed. Now an automated test (10 threads, exactly 3 succeed); removing the `FOR UPDATE` lock makes it fail (10 loans) | strong-medium: automated, shown by mutation |
| Slow overdue query | `EXPLAIN` and timing on 500k rows (80 ms; 4.3 ms after the composite index went into `schema.sql`) | medium: manual |
| Transaction rolls back on failure | Integration tests check that a refused borrow leaves no loan row and no stock change. The explicit `rollback()` call itself is **not** proven (mutation survived: closing the connection also discards the work) | medium-weak |
| Console menu behaviour | Demo only | **weak** |
| Schema constraints | `negative-tests` run by hand in Task 02; CHECK and FK cases also in `JdbcRepositoryIntegrationTest` | medium-strong |

## 5. Coverage reality
Lines, whole project **70.9%** (was 47.7% before the integration tests): `service.impl`, `factory`, `strategy`, `exception` 100%, `api` 97%, `domain` 94%, **`repository.jdbc` 84.7%** (was 0%). **Still 0%:** `app` (console), `Main`, `ApiMain`, `DatabaseConnection`. What needs a console, or the real application wiring, has no automated test.

## 6. What is not tested (honest list)
- The explicit `rollback()` call is not proven by any test (equivalent mutant); there is no test that kills the connection mid-transaction.
- The integration tests need a local MySQL and the `library_test` database; on a machine without it they are skipped, not failed.
- No automated performance or concurrency test; the probes are scripts run by hand on one machine, one run each.
- No test of `Main`, `ApiMain`, `ConsoleMenu`, `ConsoleIO`.
- No automated check of the layer rules (they were checked by `grep` and can break without anyone noticing).
- No vulnerability scan of dependencies, no external security review, no HTTPS.
- No test data beyond the seed and the generated 500k rows; no long-running (soak) test.

## 7. Next steps, in order of value
1. ~~JDBC integration tests~~ done and passing (11 tests). `library_test` was created once with `database/create_test_db.sql` by an administrator.
2. **Layer rules as a test** (for example ArchUnit) replacing the manual `grep`.
3. ~~Apply the composite index~~ done: `idx_loan_open_due (return_date, due_date)` is in `schema.sql` (80 ms to 4.3 ms). Keep `PerfSql.java` as a regression check.
4. Pagination for list endpoints, then re-run the load test.
5. Optionally a mutation tool (PIT) instead of manual mutation checks.

## 8. How to run
```bash
mvn test                       # 115 tests (11 need library_test) + coverage report in target/site/jacoco/index.html
LIBRARY_API_KEY=<16+ chars> mvn exec:java@api -Dexec.args=8089     # then the scripts in evidence/task-07..09
```
