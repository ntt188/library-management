# Test strategy

One page that says what is tested, at which level, how, and what is **not** tested. Details live in `TESTING.md`, `SECURITY.md`, `PERFORMANCE.md`.
Numbers: 104 automated tests, all passing; line coverage 47.7% (JaCoCo, `evidence/coverage/`).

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
| Database integration | SQL, constraints, transactions | Hand-run demos and `negative-tests` against MySQL (Tasks 02, 03, 07, 08) | – | **no** |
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
| SQL injection | Code review (only `PreparedStatement`), demo on real MySQL | medium: demo only, no automated test |
| Two borrows of the last copy | Probe on real MySQL (1 success of 30) | medium: manual |
| Same member borrowing in parallel above the limit | Probe on real MySQL; was a real bug (9 loans, limit 3), fixed | medium: manual, no automated test |
| Slow overdue query | `EXPLAIN` and timing on 500k rows (80 ms; 3.8 ms with a better index, not applied) | medium: manual |
| Transaction really rolls back on failure | Seen in demo only | **weak** |
| Console menu behaviour | Demo only | **weak** |
| Schema constraints | `negative-tests` run by hand in Task 02 | medium: manual |

## 5. Coverage reality
Lines: `service.impl`, `factory`, `strategy` 100%, `api` 97%, `domain` 94%. **0%:** `repository.jdbc`, `app` (console), `Main`, `ApiMain`, `DatabaseConnection`. This matches the table above: what needs MySQL or a console has no automated test.

## 6. What is not tested (honest list)
- JDBC repositories, SQL text, transaction rollback and the race fix are not covered by automated tests.
- No automated performance or concurrency test; the probes are scripts run by hand on one machine, one run each.
- No test of `Main`, `ApiMain`, `ConsoleMenu`, `ConsoleIO`.
- No automated check of the layer rules (they were checked by `grep` and can break without anyone noticing).
- No vulnerability scan of dependencies, no external security review, no HTTPS.
- No test data beyond the seed and the generated 500k rows; no long-running (soak) test.

## 7. Next steps, in order of value
1. **JDBC integration tests on a dedicated test database** (needs a database the application user may create or reset). This would also turn the race fix into an automated test and cover 0%-areas such as transactions. Blocked today because `library_user` cannot create databases.
2. **Layer rules as a test** (for example ArchUnit) replacing the manual `grep`.
3. **Apply the composite index** `(return_date, due_date)` to `schema.sql`, then keep the timing script as a regression check.
4. Pagination for list endpoints, then re-run the load test.
5. Optionally a mutation tool (PIT) instead of manual mutation checks.

## 8. How to run
```bash
mvn test                       # 104 tests + coverage report in target/site/jacoco/index.html
LIBRARY_API_KEY=<16+ chars> mvn exec:java@api -Dexec.args=8089     # then the scripts in evidence/task-07..09
```
