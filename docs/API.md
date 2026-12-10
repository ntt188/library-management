# REST API (Task 07)

A second front door for the same services. The console app (`Main`) is unchanged; `ApiMain` starts an HTTP server instead.

## Run
```bash
# 1. database ready (database/schema.sql then database/seed.sql), db.properties filled in
mvn exec:java@api                      # no setup: a random key is printed on start
# or a fixed key for demos (at least 16 characters, your own value; see docs/SECURITY.md):
LIBRARY_API_KEY=demo-local-key-1234 mvn exec:java@api   # http://127.0.0.1:8080/api
mvn exec:java@api -Dexec.args=8089     # another port
./evidence/task-07/api-demo.sh         # demo calls (expects port 8089 and the same key in the environment)
```
Every request must send `X-API-Key: <key>`; `POST` bodies must be `Content-Type: application/json`.
The server listens on **127.0.0.1 only**. Security details: `docs/SECURITY.md`. Speed and concurrency: `docs/PERFORMANCE.md`.

## Endpoints
| Method and path | Body | Success | Errors |
|---|---|---|---|
| `GET /api/books` or `?title=kw` | – | 200 list | – |
| `POST /api/books` | `{title, isbn, categoryId, copies}` | 201 book | 400 blank title/ISBN, duplicate ISBN, bad copies |
| `GET /api/members` | – | 200 list | – |
| `POST /api/members` | `{name, email, type}` (`STUDENT`/`TEACHER`, any case) | 201 member | 400 bad type, blank name, bad or duplicate email |
| `POST /api/loans` | `{memberId, bookId}` | 201 loan (due date from the member type) | 404 unknown member/book; 409 no copy left, member limit reached |
| `POST /api/loans/{id}/return` | – | 200 loan with `returnDate` and `fineAmount` | 404 unknown loan; 409 already returned |
| `GET /api/loans/overdue` | – | 200 list | – |

Without the key: 401 (for every path). Any other path is 404, a known path with a wrong method is 405, broken JSON or a missing field is 400,
a body over 16 KiB is 413, a wrong content type is 415.
Every response, including errors, is JSON; errors look like `{"error": "..."}`. Dates are ISO text (`2026-12-08`).

## Status mapping (`ApiServer.statusOf`)
| Exception | HTTP | Meaning |
|---|---|---|
| `InvalidInputException` | 400 | the request is wrong |
| `BookNotFound`, `MemberNotFound`, `LoanNotFound` | 404 | the thing does not exist |
| `BookNotAvailable`, `BorrowLimitExceeded`, `LoanAlreadyReturned` | 409 | the request is valid but a business rule refuses it |
| `DataAccessException`, anything unexpected | 500 | client gets only "Internal server error"; the cause goes to the server log |

## Design
- `com.library.api.ApiServer` uses only the **service interfaces**, domain and exception types. It does not import `repository.jdbc`, `java.sql` or `util`. Business rules are not repeated: the API calls `BorrowService.borrowBook`, which already applies the limit, due date and transaction.
- Built on the JDK's `com.sun.net.httpserver.HttpServer` with 16 worker threads; the only new dependency is **Gson 2.10.1** (JSON). No Spring, to match the "plain Java + JDBC" scope of the project.
- DTOs live in `com.library.api.dto` (`AddBookRequestDto`, `RegisterMemberRequestDto`, `BorrowRequestDto`, `BookResponseDto`, `MemberResponseDto`, `LoanResponseDto`, `ErrorResponseDto`): one record per JSON shape, so the JSON does not change when a domain class changes. See `docs/ARCHITECTURE.md`, section 8.
- `ApiMain` is a second composition root. Its wiring copies `Main` on purpose so `Main` stays untouched.

## Tests
`ApiServerTest` (19) and `ApiSecurityTest` (15) make **real HTTP calls** to a server on a free port, with fake repositories (no MySQL). Total for the project is now 104 tests.
Result and evidence: `evidence/task-07/`, `evidence/task-08/`.

## Known limits
- One shared API key, no users or roles, no HTTPS (localhost only); see `docs/SECURITY.md`.
- No pagination (`GET /api/books` and `/api/loans/overdue` return every row), no `PUT`/`DELETE`.
- Load and concurrency were tested by hand-run scripts on one machine (`docs/PERFORMANCE.md`), not in `mvn test`.
- No test for `ApiMain` and no automated test that runs the API against real MySQL (that was checked by hand, see `evidence/task-07/api-demo-output.txt`).
- Under `mvn exec:java` the driver is loaded explicitly in `ApiMain` (the automatic lookup failed in handler threads: "No suitable driver").
