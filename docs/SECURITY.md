# Security (Task 08)

Scope: the REST API (`com.library.api`), the database access code and the way secrets are handled. This is a review plus fixes
for a small project, not a penetration test by a third party.

## Run with a key
```bash
LIBRARY_API_KEY=<at least 16 characters> mvn exec:java@api        # use your own value; do not commit it
curl -H "X-API-Key: <the same key>" http://127.0.0.1:8080/api/books
```
Without `LIBRARY_API_KEY` the server makes a random key for that run and prints it once to the console.
A key shorter than 16 characters makes `ApiServer` refuse to start (fail secure).

## What is protected and how
| Risk | Measure | Where | Evidence |
|---|---|---|---|
| Anyone can call the API | Every request needs header `X-API-Key`; otherwise 401. The check runs before routing, so unknown paths are 401 too (no endpoint discovery) | `ApiServer.isAuthenticated` | `ApiSecurityTest` (7 tests), demo steps 1-3 |
| Key guessed by timing | Constant-time comparison (`MessageDigest.isEqual`) | `ApiServer.isAuthenticated` | mutation 2 in `evidence/task-08/mutation-check.txt` |
| Key leaked through code or git | Key comes from the environment, never from source; not printed when taken from the environment; `db.properties` is git-ignored | `ApiMain`, `.gitignore` | key searched in all files and in the server log: 0 hits |
| Reachable from other machines | Server binds to `127.0.0.1` only | `ApiServer.start` | `evidence/task-07/listen-address.txt` |
| SQL injection | Only `PreparedStatement` with `?`; the one concatenation in SQL is the constant column list; no `createStatement` anywhere | `repository/jdbc/*` | demo steps 5-7 on real MySQL: `' OR '1'='1` returns `[]`, `'; DROP TABLE book; --` leaves all 6 tables, the text is stored as plain text (`db-after-attacks.txt`) |
| Script injection (XSS) | API returns only JSON; Gson escapes `<` and `>`; header `X-Content-Type-Options: nosniff` | `Json`, `ApiServer.send` | demo step 8, `ApiSecurityTest.htmlInInput_...` |
| Huge request bodies | Body limit 16 KiB, read with a cap, then 413 | `ApiServer.body` | demo step 11, `bodyOverLimit_returns413` |
| Wrong content type | Only `application/json`, otherwise 415 | `ApiServer.body` | demo step 9 |
| Oversized text reaching the DB | Length limits equal to the column sizes (title 255, isbn 20, name/email 150) give 400 instead of a database error | `ApiServer.maxLength` | demo step 10, `tooLongFields_return400...` |
| Information leak in errors | Business errors give a short message; database and unexpected errors give only "Internal server error" and the cause stays in the server log; no stack trace or class name in any body | `ApiServer.handle` | `errorBodies_neverContainStackTraces...`, `unexpectedFailure_returns500...` |
| Cached sensitive responses | `Cache-Control: no-store` | `ApiServer.send` | demo step 13 |
| Business rule bypass under concurrency | The member limit is re-checked inside the borrow transaction after locking the member row (found in Task 09: one student got 9 loans with limit 3) | `JdbcLoanRepository.saveBorrow` | `evidence/task-09/concurrency-probe-*.txt` |
| Database account too powerful | The application user cannot create other databases (seen when a scratch database was refused) | MySQL grants | observed, not designed by this project; not audited further |

Tests: `src/test/java/com/library/api/ApiSecurityTest.java` (15 tests, real HTTP calls). Mutation check: 4 deliberate breaks
(auth off, prefix key match, no body limit, no length check) each made at least one test fail (`evidence/task-08/mutation-check.txt`).

## Not done (honest limits)
- **No HTTPS.** Traffic is plain HTTP on localhost. Do not expose the port to a network without a TLS-terminating proxy.
- **One shared key, no users or roles.** Anyone with the key can do everything; actions are not tied to a person; no audit log; no key rotation.
- **No rate limiting or lockout.** Wrong keys can be tried without limit (the key is long, but nothing slows an attacker down).
- **Key printed to the console** when it is generated (acceptable for local use only).
- `db.properties` holds the DB password as plain text in a git-ignored local file; no secret manager.
- Dependencies (`gson 2.10.1`, `mysql-connector-j 8.4.0`) were **not** scanned for known vulnerabilities.
- `LIKE` wildcards (`%`, `_`) in the search text are not escaped. This is not injection, but a user can match more rows than typed.
- The console menu has no login at all (it is a local program run by one person).
- Not reviewed by anyone else; no automated security scanner was run.
