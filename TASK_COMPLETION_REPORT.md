# TASK COMPLETION REPORT

**Project:** Library Management System (Java 17, Maven, MySQL, JDBC, JUnit 5)
**Mock requirement:** tối thiểu 5 task / 5 skill. **Mục tiêu thực hiện:** 6 task / 6 skill.

> Chỉ ghi nhận công việc đã thực sự hoàn thành và có evidence. Mentor Review chỉ được điền bởi Mentor.

## Summary

| Task | Name | Skill | Status | Mentor Confirmation |
|---|---|---|---|---|
| 01 | Architecture & Package Structure | Software Design | COMPLETED (đã commit) | Pending |
| 02 | Database Schema (MySQL) | Database Design | COMPLETED (đã commit) | Pending |
| 03 | Core Business Logic | Java SE | COMPLETED (đã commit) | Pending |
| 04 | SOLID Refactor | SOLID Principles | COMPLETED (đã commit) | Pending |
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

#### 1. Original Requirement
Tự xây dựng project thực hành bằng Java và áp dụng skill trong danh sách Phase 1; mỗi task ghi rõ skill, nội dung thực hiện, kết quả.

#### 2. Skill Applied
Java SE (OOP: encapsulation, inheritance, polymorphism, abstraction; Collections; Exception Handling; JDBC; `java.time`).

#### 3. Objective
Triển khai các nghiệp vụ chính của thư viện bằng Java: quản lý sách, thành viên, mượn/trả sách, tính phạt trễ hạn, tương tác với MySQL qua JDBC, có console menu chạy được.

#### 4. Work Performed
- Viết domain: `Member` (abstract) với `Student`/`Teacher`, `Book`, `Loan`.
- Viết 9 custom exception kế thừa `LibraryException`.
- Viết `DatabaseConnection` và 3 repository JDBC dùng `PreparedStatement`, try-with-resources.
- Viết 3 service implementation và `ConsoleMenu`, wiring trong `Main`.
- Chạy kịch bản demo (input từ file) trên MySQL thật, kiểm tra dữ liệu sau demo.

#### 5. Implementation Details
- **Encapsulation:** field private, `Book` và `Loan` validate dữ liệu trong constructor.
- **Inheritance / Polymorphism / Abstraction:** `Member` có các hàm abstract `getMaxBooks()`, `getLoanDays()`; `Student` (3 sách, 14 ngày) và `Teacher` (5 sách, 30 ngày). `BorrowServiceImpl` dùng `member.getMaxBooks()` mà không kiểm tra loại member.
- **Collections:** `List` cho kết quả truy vấn, `Optional` cho tìm theo id, `LinkedHashMap<Integer, Item>` cho menu.
- **Exception Handling:** exception nghiệp vụ (`BookNotAvailableException`, `BorrowLimitExceededException`, `LoanAlreadyReturnedException`, `InvalidInputException`...) và `DataAccessException` bọc `SQLException`; `ConsoleMenu` bắt `LibraryException` để in lỗi thân thiện.
- **JDBC:** `saveBorrow`/`saveReturn` chạy trong transaction (commit/rollback); câu lệnh `UPDATE ... WHERE available_copies > 0` chống hai người mượn bản cuối cùng cùng lúc.
- **Tiền phạt:** 1000 VND/ngày trễ, dùng `BigDecimal`. Đây là hằng số tạm thời trong `BorrowServiceImpl`; Task 05 sẽ thay bằng Strategy.
- **Có chủ đích để lại cho Task 05:** switch tạo `Student`/`Teacher` trong `MemberServiceImpl` và `JdbcMemberRepository` sẽ chuyển thành Factory.
- **Giới hạn đã biết:** chưa quản lý tác giả/category từ Java (nhập `categoryId` bằng số); chưa có unit test (Task 06).
- Thay đổi so với Task 01 được ghi trong `docs/ARCHITECTURE.md` mục 6 (Main chuyển sang root package, `service.impl`, `saveBorrow`/`saveReturn`).

#### 6. Results
- `mvn compile` thành công; `mvn exec:java` chạy console app kết nối MySQL.
- Kịch bản demo (xem `evidence/task-03/demo-transcript.txt`): liệt kê và tìm sách; đăng ký member; mượn 3 sách thành công; liệt kê loan quá hạn; trả sách trễ 14 ngày → phạt 14000.00 VND; thêm sách.
- Các lỗi nghiệp vụ được xử lý, không crash: sách hết bản, vượt giới hạn mượn (3 sách cho Student), member/loan không tồn tại, trả sách hai lần, ISBN trùng, email trùng, loại member sai, lựa chọn menu sai, nhập chữ thay vì số.
- Kiểm tra DB sau demo: `available_copies = total_copies − số loan đang mượn` đúng với cả 5 sách.
- Chưa kiểm tra: kiểm thử tự động (Task 06); tình huống đồng thời thật sự (hai người mượn cùng lúc) chưa được chạy thử.

#### 7. Evidence
- `evidence/task-03/01-demo-browse-register-borrow.png`, `02-demo-return-errors.png`: render từ output thật của lần chạy demo.
- `evidence/task-03/03-db-consistency.png`: kết quả `consistency-check.sql` sau demo.
- `evidence/task-03/04-dependency-check.png`: kiểm tra lại dependency rules (không vi phạm; JDBC chỉ nằm trong `repository.jdbc` và `util`).
- Text: `demo-input.txt`, `demo-output.txt`, `demo-transcript.txt`, `consistency-output.txt`, `dependency-check.txt`.
- Source: `domain/Member.java`, `domain/Student.java`, `domain/Teacher.java`, `domain/Loan.java`, `service/impl/BorrowServiceImpl.java`, `repository/jdbc/JdbcLoanRepository.java`, `app/ConsoleMenu.java`, `Main.java`, `exception/*`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Skill được áp dụng, ghi rõ | Java SE – Verified |
| Nội dung thực hiện và kết quả | Mục 4, 5, 6 – Verified |
| Evidence | Có – Verified |
| Source code liên quan | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending


## TASK 04: SOLID REFACTOR

#### 1. Original Requirement
Tự xây dựng project thực hành bằng Java và áp dụng skill trong danh sách Phase 1; mỗi task ghi rõ skill, nội dung thực hiện, kết quả.

#### 2. Skill Applied
SOLID Principles (SRP, OCP, LSP, ISP, DIP).

#### 3. Objective
Rà soát code Task 03, refactor ở những chỗ thật sự vi phạm, và chỉ ra nguyên tắc SOLID nào được thể hiện ở đâu trong source code (không áp dụng máy móc).

#### 4. Work Performed
- Rà soát code theo 5 nguyên tắc, kết quả trong `docs/SOLID_REVIEW.md` (bảng nguyên tắc → file:dòng → trạng thái).
- 3 refactor có chủ đích (không đổi hành vi):
  1. **DIP:** thêm interface `ConnectionProvider`; 3 JDBC repository phụ thuộc interface này thay vì lớp cụ thể `DatabaseConnection`.
  2. **SRP:** tách `ConsoleIO` (đọc/in/parse số) ra khỏi `ConsoleMenu` (chỉ điều phối menu).
  3. **SRP / encapsulation:** chuyển luật "đã đạt giới hạn mượn" và "tính hạn trả" vào `Member` (`hasReachedLimit`, `dueDateFrom`); `BorrowServiceImpl` gọi các hàm này.
- Chạy lại cùng bộ input demo của Task 03 trên cùng dữ liệu seed để so sánh hành vi trước/sau.

#### 5. Implementation Details
| Nguyên tắc | Trạng thái | Vị trí |
|---|---|---|
| SRP | Refactored | `app/ConsoleIO.java`, `app/ConsoleMenu.java`, `domain/Member.java:32,37`, `service/impl/BorrowServiceImpl.java:49,56` |
| OCP | Đã đạt một phần | Menu (`ConsoleMenu.java:33`) và `Member` subclass đạt; **chưa đạt:** `switch` tạo member (`MemberServiceImpl.java:34`, `JdbcMemberRepository.java:99`) và hằng số phạt (`BorrowServiceImpl.java:23`), sẽ xử lý bằng Factory/Strategy ở Task 05 |
| LSP | Đã đạt, chưa có test | `Member` → `Student`/`Teacher`; `BorrowServiceImpl` chỉ dùng kiểu `Member`. Test cho mọi lớp con làm ở Task 06 |
| ISP | Đã đạt, không đổi | Interface nhỏ (2–5 method), client dùng hết method; không tách chỉ để minh họa |
| DIP | Refactored + đã đạt | `util/ConnectionProvider.java`, JDBC repositories; service phụ thuộc repository interface; chỉ `Main` biết lớp cụ thể |

#### 6. Results
- Diff: 10 file thay đổi (+123 / −77 dòng), trong đó 2 file mới `ConsoleIO.java`, `ConnectionProvider.java`.
- Cùng input + cùng seed: transcript trước và sau refactor **giống hệt** (89 dòng, không khác biệt).
- `mvn compile` và `mvn test` (smoke test) thành công. Dependency rules không vi phạm.
- Giới hạn: không có unit test chứng minh "hành vi không đổi", bằng chứng hiện là so sánh transcript demo; OCP mới đạt một phần cho đến Task 05; refactor nhỏ vì code Task 03 đã khá sạch.

#### 7. Evidence
- `evidence/task-04/01-refactor-diffstat.png`, `02-refactor-diff-member-rules.png`, `03-behaviour-unchanged.png`, `04-dependency-check.png` (render từ output thật của `git diff`, `diff`, `grep`).
- Text: `refactor.diff`, `refactor-diffstat.txt`, `behaviour-comparison.txt`, `demo-transcript-after-refactor.txt`, `dependency-check.txt`.
- Tài liệu: `docs/SOLID_REVIEW.md`.
- Source: `app/ConsoleIO.java`, `app/ConsoleMenu.java`, `domain/Member.java`, `util/ConnectionProvider.java`, `util/DatabaseConnection.java`, `service/impl/BorrowServiceImpl.java`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Skill được áp dụng, ghi rõ | SOLID Principles – Verified |
| Nội dung thực hiện và kết quả | Mục 4, 5, 6 – Verified |
| Evidence | Có – Verified |
| Source code liên quan | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending


## TASK 05: DESIGN PATTERNS
*(Chưa thực hiện)*

## TASK 06: UNIT TESTING
*(Chưa thực hiện)*

---

Mỗi task khi hoàn thành sẽ có đủ 9 mục: Original Requirement, Skill Applied, Objective, Work Performed, Implementation Details, Results, Evidence, Requirement Verification, Mentor Review.
