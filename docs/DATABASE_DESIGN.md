# Database Design – library_db (MySQL 8, InnoDB)

Scripts: [`database/schema.sql`](../database/schema.sql), [`seed.sql`](../database/seed.sql), [`verify.sql`](../database/verify.sql), [`negative-tests.sql`](../database/negative-tests.sql)

## 1. ERD

```mermaid
erDiagram
    CATEGORY ||--o{ BOOK : "classifies"
    BOOK ||--o{ BOOK_AUTHOR : "has"
    AUTHOR ||--o{ BOOK_AUTHOR : "writes"
    BOOK ||--o{ LOAN : "is borrowed in"
    MEMBER ||--o{ LOAN : "makes"

    CATEGORY { int id PK
               varchar name UK }
    AUTHOR { int id PK
             varchar name }
    BOOK { int id PK
           varchar isbn UK
           varchar title
           smallint publish_year
           int category_id FK
           int total_copies
           int available_copies }
    BOOK_AUTHOR { int book_id PK,FK
                  int author_id PK,FK }
    MEMBER { int id PK
             varchar name
             varchar email UK
             enum member_type
             date joined_date }
    LOAN { int id PK
           int book_id FK
           int member_id FK
           date borrow_date
           date due_date
           date return_date
           decimal fine_amount }
```

## 2. Tables

| Table | Purpose | Key constraints |
|---|---|---|
| `category` | Book category | PK `id`, UNIQUE `name` |
| `author` | Author | PK `id` |
| `book` | Book and its stock | PK `id`, UNIQUE `isbn`, FK `category_id`, CHECK `0 ≤ available_copies ≤ total_copies` |
| `book_author` | Link table book ↔ author (N–N) | Composite PK `(book_id, author_id)`, 2 FK with `ON DELETE CASCADE` |
| `member` | Library member | PK `id`, UNIQUE `email`, ENUM `member_type` (STUDENT/TEACHER) |
| `loan` | Borrow record | PK `id`, FK `book_id`, FK `member_id`, CHECK `due_date ≥ borrow_date`, CHECK `fine_amount ≥ 0` |

## 3. Relationships
- Category 1–N Book: each book belongs to exactly one category.
- Book N–N Author: resolved by `book_author`.
- Member 1–N Loan and Book 1–N Loan: `loan` records who borrowed which book and when. `return_date IS NULL` means still borrowed.

## 4. Design decisions
- **Data types:** `DECIMAL(10,2)` for money (never FLOAT), `DATE` for dates, `ENUM` for the fixed set of member types (used by the Strategy pattern in Task 05), `utf8mb4` for Vietnamese text.
- **Constraints in the database, not only in Java:** UNIQUE, CHECK, FK and NOT NULL protect data even if application code has a bug.
- **No cascade on `loan`:** members and books with loan history cannot be deleted, so history is preserved.
- **Indexes:** on `loan(member_id)`, `loan(book_id)` and the composite `loan(return_date, due_date)` for "loans of a member", "loans of a book" and "overdue" queries. PK and UNIQUE columns are indexed automatically.
  - **Change after Task 09:** the original index on `loan(due_date)` was not used by the overdue query (`return_date IS NULL AND due_date < ?`; measured on 500,004 loans: full scan, 80 ms) because nearly every loan has `due_date` in the past. It was replaced by `idx_loan_open_due (return_date, due_date)`: 4.3 ms on the same data (`docs/PERFORMANCE.md`, `evidence/task-09/sql-timing-after-index-fix.txt`). The ERD image of Task 02 shows the older index.
- **`available_copies` is stored (denormalized)** instead of computed from `loan` each time. It is a deliberate trade-off for simple, fast reads; the service layer must update it together with the loan (Task 03).
- **`fine_amount` is stored on `loan`** when the book is returned, so a later change of fine rules does not alter historical data.

## 5. Normalization
- **1NF:** all columns hold single values; the multi-author list is a separate table, not a comma-separated column.
- **2NF:** in `book_author` there are no non-key columns; every other table has a single-column PK.
- **3NF:** category name lives only in `category`, member data only in `member`; non-key columns do not depend on other non-key columns.
- The only intentional exception is `book.available_copies` (see above).
