# Performance and concurrency tests (Task 09)

Everything here was measured on one local machine (MySQL 8.2, Java 17, JDBC, no connection pool).
Numbers show relative behaviour; they are not a benchmark of production hardware.

Tools (not part of `src/`): `evidence/task-09/PerfSql.java` (SQL timing and `EXPLAIN`) and `evidence/task-09/ApiLoad.java`
(HTTP load and concurrency probes). Data set for the SQL test: 10,004 books, 20,003 members, 500,004 loans (5,001 unreturned), loaded with a
recursive CTE into `library_db`, then the database was re-created from `schema.sql` and `seed.sql`.

## 1. SQL speed (`evidence/task-09/sql-timing-before-index-fix.txt`)
Median of 30 runs, the exact SQL of the repositories:
| Query | Plan (`EXPLAIN`) | Median |
|---|---|---|
| ISBN exists (`WHERE isbn = ?`) | `const`, `uq_book_isbn` | 0.18 ms |
| Active loans of a member | `ref`, `idx_loan_member` | 0.26 ms |
| Book search `title LIKE '%..%'` (10k books) | `ALL` (full scan, a leading `%` cannot use an index) | 3.1 ms |
| **Overdue loans** (`return_date IS NULL AND due_date < ?`) | **`ALL` (full scan), `idx_loan_due_date` is NOT used** | **80 ms** |
| Overdue loans with an experimental index `(return_date, due_date)` | `range` on the new index | **3.8 ms (about 20x faster)** |

**Finding that corrects an earlier statement:** `docs/DATABASE_DESIGN.md` says `idx_loan_due_date` serves the overdue query. With 500k rows it does not:
almost every loan has `due_date < today`, so that index selects nearly all rows and the optimizer rightly prefers a scan. The selective condition is
`return_date IS NULL`. Dropping `idx_loan_due_date` changed nothing (79 ms), and re-creating it changed nothing (80 ms).
A composite index `(return_date, due_date)` fixes it. **It is now in `schema.sql`** as `idx_loan_open_due` (replacing `idx_loan_due_date`). Re-measured with the new schema on the same data (`evidence/task-09/sql-timing-after-index-fix.txt`): overdue query **4.3 ms** (`range` on the new index); control with the index dropped 78.6 ms; index re-created 4.2 ms.
The member and book indexes could not be dropped for comparison because foreign keys need them.

Opening one JDBC connection costs about 1 ms; the code opens one per query (no pool), which is fine at this size but is a limit under heavy load.

## 2. API throughput (`api-load-baseline.txt`, `api-load-after.txt`)
First version: `HttpServer` with the default executor handles requests **one at a time**. Latency grew with concurrency
(`GET /books?title=...`: p50 5 ms with 1 client, 39 ms with 10, throughput stuck near 250 req/s, p95 over 1 s with 50 clients).
Fix: a fixed pool of 16 worker threads (`ApiServer.WORKER_THREADS`). Same test afterwards:
| Request | Clients | Before | After |
|---|---|---|---|
| Book search (111 rows, 12 KB) | 10 | 247 req/s, p50 39 ms | **1237 req/s**, p50 7.7 ms |
| Book search | 50 | 262 req/s, p95 1086 ms | **1289 req/s**, p95 43 ms |
| Overdue list (5,001 rows, 555 KB) | 10 | 11 req/s, p50 871 ms | 72 req/s, p50 130 ms |
| All books (10,004 rows, 1.1 MB) | 10 | 78 req/s | 302 req/s |

With one client nothing changed (as expected). The large lists show a real limit: **`GET /api/books` and `/api/loans/overdue` have no pagination**
and return every row (1.1 MB and 555 KB here). The overdue list is also bound by the missing composite index above.

## 3. Concurrency probes on real MySQL (`concurrency-probe-*.txt`)
| Probe | Result |
|---|---|
| 30 members borrow the **last copy** of one book at the same time | exactly 1 x `201`, 29 x `409`; `available_copies = 0`. The guarded `UPDATE ... available_copies > 0` works. Re-run after the fix: same |
| **One student (limit 3)** sends 10 borrow requests for 10 different books at the same time | **BEFORE the fix: 9 x `201`; the database held 9 open loans for a Student (limit 3).** This was a real bug: the limit was checked in the service, then the loan was inserted in a later step, so parallel requests all passed the check |
| Same probe after the fix, 3 runs | 3 x `201`, 7 x `409` each time; database holds 3 open loans per student |

Fix (`LoanRepository.saveBorrow(loan, maxActiveLoans)`, `JdbcLoanRepository`): inside the borrow transaction, lock the member row (`SELECT ... FOR UPDATE`), count the member's unreturned loans, and refuse at the limit.
The number comes from `Member.getMaxBooks()`, and a unit test checks that the service passes it. The race itself is shown only by the probe on real MySQL (no automated test; unit tests use fake repositories that cannot race).

## Not done
- No coverage of the load of many different users, long runs (soak test), or very large result sets beyond the sizes above.
- Results are from one machine and one run; no statistical comparison between runs, no profiler.
- The probes are scripts started by hand, not part of `mvn test`.
- No connection pool, no pagination.
- The race fix covers the borrow limit; other multi-step rules (for example two returns of the same loan at the same instant) were not probed.
