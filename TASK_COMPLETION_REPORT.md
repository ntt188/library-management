# TASK COMPLETION REPORT

**Project:** Library Management System (Java 17, Maven, MySQL, JDBC, JUnit 5)
**Mock requirement:** tối thiểu 5 task / 5 skill. **Mục tiêu thực hiện:** 6 task / 6 skill.

> Chỉ ghi nhận công việc đã thực sự hoàn thành và có evidence. Mentor Review chỉ được điền bởi Mentor.

## Summary

| Task | Name | Skill | Status | Mentor Confirmation |
|---|---|---|---|---|
| 01 | Architecture & Package Structure | Software Design | REVIEW (chờ xác nhận) | Pending |
| 02 | Database Schema (MySQL) | Database Design | REVIEW (chờ xác nhận) | Pending |
| 03 | Core Business Logic | Java SE | NOT STARTED | Pending |
| 04 | SOLID Refactor | SOLID Principles | NOT STARTED | Pending |
| 05 | Design Patterns | Software Design Patterns | NOT STARTED | Pending |
| 06 | Unit Testing | Java Testing | NOT STARTED | Pending |

---

## TASK 01: ARCHITECTURE & PACKAGE STRUCTURE

#### 1. Original Requirement
Tự xây dựng project thực hành bằng Java và áp dụng skill trong danh sách Phase 1; mỗi task ghi rõ skill, nội dung thực hiện, kết quả.

#### 2. Skill Applied
Software Design (Layered Architecture, Package Structure, Separation of Concerns, Dependency Management).

#### 3. Objective
Xác lập kiến trúc phân tầng, trách nhiệm từng package và hợp đồng (interface) giữa các tầng để các task sau xây dựng lên mà không phải viết lại.

#### 4. Work Performed
- Thiết kế kiến trúc `app → service → repository (interface) ← repository.jdbc`, tài liệu hóa trong `docs/ARCHITECTURE.md` (sơ đồ, bảng trách nhiệm, 4 dependency rules, workflow mượn sách).
- Tạo `package-info.java` cho 9 package mô tả trách nhiệm và giới hạn.
- Định nghĩa 3 repository interface và 3 service interface.
- Tạo 3 domain class dạng khung (`Book`, `Member`, `Loan`) để interface có kiểu dữ liệu.
- Build và kiểm tra dependency rules bằng lệnh `grep`.

#### 5. Implementation Details
- Repository: `BookRepository`, `MemberRepository`, `LoanRepository`.
- Service: `BookService`, `MemberService`, `BorrowService`.
- Quyết định: service chỉ phụ thuộc interface của repository (không biết JDBC/MySQL); SQL chỉ nằm trong `repository.jdbc`; không dùng DTO/Controller/framework vì không cần cho MVP.
- Chưa có implementation của service/repository, `strategy`, `factory`, `exception`, `util` (chỉ có `package-info`): sẽ làm ở Task 02–05.
- Domain class mới là khung dữ liệu; kế thừa Student/Teacher thuộc Task 03.

#### 6. Results
- Project compile thành công (19 file, `BUILD SUCCESS`).
- Cả 4 dependency rule được kiểm tra bằng grep, không có vi phạm. Lưu ý: kết quả này còn đơn giản vì code còn ít; sẽ chạy lại sau Task 03 và Task 04.

#### 7. Evidence
- Tài liệu: `docs/ARCHITECTURE.md`
- Build: `evidence/task-01/build-output.txt`
- Dependency check và cây package: `evidence/task-01/dependency-check.txt`
- Screenshot cây package: `evidence/task-01/01-package-tree.png`
- Screenshot build `BUILD SUCCESS`: `evidence/task-01/02-build-success.png`
  (Ảnh được render từ output thật của lệnh `find` và `mvn clean compile` chạy ngày 2026-12-08, không phải ảnh chụp cửa sổ IDE.)
- Source: `src/main/java/com/library/repository/BookRepository.java`, `.../service/BorrowService.java`, `.../domain/Loan.java`, `.../*/package-info.java`

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Có skill được áp dụng, ghi rõ | Software Design – Verified |
| Nội dung thực hiện và kết quả | Mục 4, 6 – Verified |
| Evidence | Có, trong `evidence/task-01/` – Verified |
| Source code liên quan | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending

## TASK 02: DATABASE SCHEMA (MYSQL)

#### 1. Original Requirement
Tự xây dựng project thực hành bằng Java và áp dụng skill trong danh sách Phase 1; mỗi task ghi rõ skill, nội dung thực hiện, kết quả.

#### 2. Skill Applied
Database Design (schema, tables, PK, FK, relationships, constraints, data types, normalization).

#### 3. Objective
Thiết kế và triển khai database MySQL cho hệ thống thư viện, có ràng buộc dữ liệu ở mức database.

#### 4. Work Performed
- Thiết kế 6 bảng, ERD và giải thích chuẩn hóa (`docs/DATABASE_DESIGN.md`).
- Viết `database/schema.sql`, `seed.sql`, `verify.sql`, `negative-tests.sql`.
- Tạo database `library_db` và user `library_user` (chỉ có quyền trên `library_db`) bằng MySQL Workbench.
- Chạy schema, seed, verify và negative tests trên MySQL 8.2 qua user `library_user`.

#### 5. Implementation Details
- Bảng: `category`, `author`, `book`, `book_author` (N–N, composite PK), `member`, `loan`.
- Constraint: 5 FK, UNIQUE (`isbn`, `email`, `category.name`), CHECK (số bản sách, ngày mượn/trả, tiền phạt ≥ 0), ENUM `member_type`, NOT NULL.
- Kiểu dữ liệu: `DECIMAL(10,2)` cho tiền, `DATE` cho ngày, `utf8mb4`.
- Index: `loan(member_id)`, `loan(book_id)`, `loan(due_date)`.
- Quyết định có chủ đích: lưu `book.available_copies` (denormalize) và `loan.fine_amount`; lý do ghi trong `docs/DATABASE_DESIGN.md`.

#### 6. Results
- `schema.sql` và `seed.sql` chạy thành công (exit 0); 6 bảng có dữ liệu mẫu (author 4, book 4, book_author 4, category 3, loan 4, member 3).
- `verify.sql`: truy vấn JOIN và N–N đúng; tìm được 1 loan quá hạn (Clean Code, 14 ngày); thống kê loan theo member đúng.
- `negative-tests.sql`: cả 6 lệnh vi phạm bị MySQL từ chối (UNIQUE 1062, CHECK 3819 ×2, FK 1452, FK 1451, ENUM 1265); số bản ghi sau test không đổi (book 4, member 3).
- Chưa kiểm tra: schema chưa được dùng bởi Java code (làm ở Task 03).

#### 7. Evidence
- `evidence/task-02/00-create-database-user.png`: tạo `library_db` và `library_user` trong Workbench (ảnh chụp thật, password đã che).
- `evidence/task-02/01-verify-queries.png`, `02-negative-tests.png`, `03-loan-table-ddl.png`: render từ output thật của các lệnh `mysql` chạy ngày 2026-12-08 (không phải ảnh chụp Workbench).
- `evidence/task-02/04-erd.png`: EER Diagram của `library_db` tạo bằng Reverse Engineer trong MySQL Workbench (ảnh chụp thật), thể hiện 6 bảng, các cột PK/FK và quan hệ giữa chúng.
- Output dạng text: `verify-output.txt`, `negative-tests-output.txt`, `loan-table-ddl.txt`.
- Source: `database/schema.sql`, `database/seed.sql`, `database/verify.sql`, `database/negative-tests.sql`, `docs/DATABASE_DESIGN.md`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Skill được áp dụng, ghi rõ | Database Design – Verified |
| Nội dung thực hiện và kết quả | Mục 4, 6 – Verified |
| Evidence | Có – Verified |
| Source code liên quan | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending


## TASK 03: CORE BUSINESS LOGIC
*(Chưa thực hiện)*

## TASK 04: SOLID REFACTOR
*(Chưa thực hiện)*

## TASK 05: DESIGN PATTERNS
*(Chưa thực hiện)*

## TASK 06: UNIT TESTING
*(Chưa thực hiện)*

---

Mỗi task khi hoàn thành sẽ có đủ 9 mục: Original Requirement, Skill Applied, Objective, Work Performed, Implementation Details, Results, Evidence, Requirement Verification, Mentor Review.
