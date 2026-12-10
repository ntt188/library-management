# TASK COMPLETION REPORT

**Project:** Library Management System (Java 17, Maven, MySQL, JDBC, JUnit 5)
**Mock requirement:** tối thiểu 5 task / 5 skill. **Mục tiêu thực hiện:** 6 task / 6 skill.

> Chỉ ghi nhận công việc đã thực sự hoàn thành và có evidence. Mentor Review chỉ được điền bởi Mentor.
>
> **Phản hồi của Mentor sau buổi thuyết trình (do học viên chuyển lại, chưa có văn bản của Mentor):** project nên có **API**, **security** và **test performance**. Task 07, 08, 09 là phần làm thêm để đáp ứng ba điểm này. Mentor chưa xem hay xác nhận các task này.

## Summary

| Task | Name | Skill | Status | Mentor Confirmation |
|---|---|---|---|---|
| 01 | Architecture & Package Structure | Software Design | COMPLETED (đã commit) | Pending |
| 02 | Database Schema (MySQL) | Database Design | COMPLETED (đã commit) | Pending |
| 03 | Core Business Logic | Java SE | COMPLETED (đã commit) | Pending |
| 04 | SOLID Refactor | SOLID Principles | COMPLETED (đã commit) | Pending |
| 05 | Design Patterns | Software Design Patterns | COMPLETED (đã commit) | Pending |
| 06 | Unit Testing | Java Testing | COMPLETED (đã commit) | Pending |
| 07 | REST API (bổ sung) | Java SE / Software Design | COMPLETED (đã commit) | Pending |
| 08 | Security (bổ sung) | Security | COMPLETED (đã commit) | Pending |
| 09 | Performance / Concurrency Testing (bổ sung) | Java Testing | COMPLETED (đã commit) | Pending |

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
- Index: `loan(member_id)`, `loan(book_id)`, `loan(due_date)` (bản gốc ở Task 02; đã đổi `due_date` thành index ghép ở mục 6b bên dưới).
- Quyết định có chủ đích: lưu `book.available_copies` (denormalize) và `loan.fine_amount`; lý do ghi trong `docs/DATABASE_DESIGN.md`.

#### 6. Results
- `schema.sql` và `seed.sql` chạy thành công (exit 0); 6 bảng có dữ liệu mẫu (author 4, book 4, book_author 4, category 3, loan 4, member 3).
- `verify.sql`: truy vấn JOIN và N–N đúng; tìm được 1 loan quá hạn (Clean Code, 14 ngày); thống kê loan theo member đúng.
- `negative-tests.sql`: cả 6 lệnh vi phạm bị MySQL từ chối (UNIQUE 1062, CHECK 3819 ×2, FK 1452, FK 1451, ENUM 1265); số bản ghi sau test không đổi (book 4, member 3).
- Chưa kiểm tra: schema chưa được dùng bởi Java code (làm ở Task 03).

#### 6b. Cập nhật sau Task 09 — skill: Database Design (đã làm, đã đo)
- **Vì sao đổi:** đo trên 500.004 loan cho thấy `idx_loan_due_date (due_date)` không được dùng cho truy vấn quá hạn (`return_date IS NULL AND due_date < ?`): quét toàn bảng 80 ms (gần như mọi loan đều có `due_date` < hôm nay, nên index đó không chọn lọc; điều kiện chọn lọc là `return_date IS NULL`).
- **Thay đổi trong `database/schema.sql`:** bỏ `idx_loan_due_date`, thêm `INDEX idx_loan_open_due (return_date, due_date)`. Không có truy vấn nào khác dùng `due_date` riêng lẻ.
- **Kết quả đo lại, cùng dữ liệu:** truy vấn quá hạn **4,3 ms** (EXPLAIN: `range` trên `idx_loan_open_due`); đối chứng khi bỏ index: 78,6 ms; tạo lại: 4,2 ms. Khoảng 18 lần nhanh hơn trên dữ liệu thử này (một máy, MySQL 8.2).
- **Kiểm tra không phá gì:** `verify.sql` và `negative-tests.sql` chạy lại trên schema mới: cùng 6 lỗi ràng buộc như trước (`evidence/task-02/after-index-fix-recheck.txt`); `SHOW CREATE TABLE loan` mới ở `evidence/task-02/loan-table-ddl-after-index-fix.txt`.
- **Giới hạn:** ERD (`04-erd.png`) và ảnh/file DDL cũ của Task 02 là bản trước khi đổi index (không vẽ lại); index ghép chỉ được đo với một kiểu phân bố dữ liệu (1% loan chưa trả); bản đo ở `evidence/task-09/sql-timing-*-index-fix.txt`; Mentor chưa xem thay đổi này.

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

#### 1. Original Requirement
Mỗi task có skill rõ ràng, nội dung thực hiện, kết quả, evidence và source code. Skill của task này: Software Design Patterns.

#### 2. Skill Applied
Software Design Patterns (Strategy, Factory).

#### 3. Objective
Xử lý phần OCP còn thiếu từ Task 04: bỏ hằng số phạt và hai khối `switch` tạo Member, để thêm loại member / luật phạt mới mà không sửa code cũ.

#### 4. Work Performed
- **Strategy:** `FineStrategy` + `PerDayFineStrategy`, `StudentFineStrategy` (1000 VND/ngày), `TeacherFineStrategy` (500 VND/ngày). `BorrowServiceImpl.returnBook` lấy strategy theo loại member thay cho `FINE_PER_DAY`.
- **Factory:** `MemberFactory` (thay hai `switch` ở `MemberServiceImpl` và `JdbcMemberRepository`) và `FineStrategyFactory`; đăng ký kiểu trong `Main`.
- **Builder:** không dùng, vì class chỉ 4–6 field và đã có constructor hợp lý (giải thích trong `docs/DESIGN_PATTERNS.md`).
- Reset DB (schema + seed), chạy lại cùng input demo của Task 03/04, so sánh với transcript Task 04.
- Chạy `OcpProof` (ngoài `src/`) thêm loại `VISITOR` + luật phạt mới mà không sửa lớp có sẵn.

#### 5. Implementation Details
| Pattern | Vấn đề trước đó | Vị trí |
|---|---|---|
| Strategy | Phạt là hằng số chung cho mọi member | `strategy/*.java`, `service/impl/BorrowServiceImpl.java` (`returnBook`) |
| Factory | `switch (type)` lặp ở 2 nơi | `factory/MemberFactory.java`, `factory/FineStrategyFactory.java`, `Main.java` (đăng ký) |

**Thay đổi luật nghiệp vụ có chủ đích:** phạt Teacher là 500 VND/ngày (trước đó mọi member 1000). Student giữ nguyên. Mức 500 là lựa chọn của tôi, cần Mentor/bạn xác nhận hoặc chỉnh.

#### 6. Results
- Diff: 12 file (+148 / −29 dòng), 6 file mới trong `strategy/` và `factory/`.
- `mvn compile`, `mvn test` (smoke test) thành công.
- Demo cùng input + cùng seed: so với Task 04 chỉ khác **1 dòng** — thông báo lỗi loại member sai đổi từ `must be STUDENT or TEACHER` thành `must be one of [STUDENT, TEACHER]` (do Factory sinh ra). Các kết quả khác, gồm phạt 14000.00 của student, giữ nguyên.
- `OcpProof`: STUDENT 14 ngày → 14000.00, TEACHER → 7000.00, VISITOR mới → 28000.00, loại không biết bị từ chối.
- Dependency rules không vi phạm; `FINE_PER_DAY` và `case "STUDENT"/"TEACHER"` không còn trong `src/main`.
- Giới hạn: luật phạt Teacher mới được kiểm bằng `OcpProof`, chưa có demo end-to-end với loan quá hạn của teacher và chưa có unit test (Task 06); loại member mới muốn lưu DB còn phải thêm vào `ENUM` trong `schema.sql`; `Main` vẫn là nơi phải thêm dòng `register`.

#### 7. Evidence
- `evidence/task-05/01-strategy-and-factory-code.png`, `02-service-diff.png`, `03-behaviour-comparison.png`, `04-ocp-proof.png`, `05-dependency-check.png` (render từ output thật của lệnh/file, không phải ảnh IDE).
- Text: `patterns.diff`, `patterns-diffstat.txt`, `behaviour-diff.txt`, `demo-output-after-patterns.txt`, `dependency-check.txt`, `ocp-proof/OcpProof.java`, `ocp-proof/ocp-proof-output.txt`.
- Tài liệu: `docs/DESIGN_PATTERNS.md`, `docs/ARCHITECTURE.md` (mục 7), `docs/SOLID_REVIEW.md` (cập nhật OCP).
- Source: `strategy/`, `factory/`, `Main.java`, `service/impl/`, `repository/jdbc/JdbcMemberRepository.java`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Skill được áp dụng, ghi rõ | Software Design Patterns – Verified |
| Nội dung thực hiện và kết quả | Mục 4, 5, 6 – Verified |
| Evidence | Có – Verified |
| Source code liên quan | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending

## TASK 06: UNIT TESTING

#### 1. Original Requirement
Mỗi task có skill rõ ràng, nội dung thực hiện, kết quả, evidence và source code. Skill của task này: Java Testing.

#### 2. Skill Applied
Java Testing (JUnit 5).

#### 3. Objective
Có unit test tự động cho logic nghiệp vụ, gồm trường hợp đúng và sai, chạy được không cần MySQL, và chứng minh LSP cho mọi lớp con của `Member`.

#### 4. Work Performed
- Xóa `SmokeTest`, viết 8 class test (69 test) trong `src/test/java/com/library/`.
- Repository giả trong bộ nhớ (`support/FakeRepositories.java`) và `Clock.fixed(2026-12-08)` để test lặp lại được; không dùng Mockito.
- Test LSP tham số hóa trên mọi lớp con `Member`; test phạt Teacher 500 VND/ngày (phần còn thiếu từ Task 05).
- Kiểm tra "test có ý nghĩa không" bằng cách cố ý phá code 3 lần rồi khôi phục.

#### 5. Implementation Details
| Test class | Số test | Nội dung |
|---|---|---|
| `domain/MemberTest` | 11 | LSP cho Student/Teacher, giới hạn, hạn trả |
| `domain/BookTest`, `LoanTest` | 6 + 8 | validation, quá hạn, trả sách |
| `strategy/FineStrategyTest` | 9 | phạt Student/Teacher, biên 0 ngày |
| `factory/FactoryTest` | 5 | tạo đúng lớp, loại không hợp lệ |
| `service/BorrowServiceTest` | 13 | mượn/trả, giới hạn 3/5, hết sách, phạt, danh sách quá hạn |
| `service/MemberServiceTest`, `BookServiceTest` | 10 + 7 | validate đầu vào, trùng email/ISBN, tìm kiếm |

#### 6. Results
- `mvn test`: **69 test, 0 failure, 0 error** (BUILD SUCCESS).
- Mutation thủ công: phá `hasReachedLimit` (4 test fail), đổi mức phạt Teacher (4 fail), bỏ loanDays khỏi hạn trả (5 fail); sau khi khôi phục, 69/69 pass.
- Một lỗi trong chính test setup được sửa khi viết test (loan quá hạn dựng sẵn không trừ tồn kho làm fake vi phạm ràng buộc `available <= total`); đây là lỗi của test, không phải của code chính.
- **Giới hạn:** không test JDBC/SQL, transaction, đồng thời, `ConsoleMenu` và `Main` (chỉ kiểm bằng demo Task 03–05); fake repository không phải database thật; coverage chưa được đo ở thời điểm Task 06 (JaCoCo được thêm sau Task 09: 47,7% số dòng, xem `docs/TESTING.md`); mutation check làm thủ công 3 lần, không dùng công cụ như PIT.

#### 6b. Cập nhật sau Task 09 — skill: Java Testing (đã viết VÀ đã chạy)
- **Mục đích:** bù khoảng trống lớn nhất của Task 06: trước đó không có test tự động cho JDBC/SQL, transaction và đồng thời (coverage `repository.jdbc` = 0%).
- **Đã làm:** `src/test/java/com/library/repository/jdbc/JdbcRepositoryIntegrationTest.java` (**11 test**) và `support/TestDatabase.java` chạy trên **database test riêng `library_test`** (tạo bằng `database/create_test_db.sql`, học viên chạy bằng tài khoản quản trị): lưu/đọc sách và member, ràng buộc (FK, UNIQUE, CHECK), `saveBorrow` giảm tồn kho cùng lúc với tạo loan, từ chối khi hết bản, từ chối khi chạm giới hạn mà không đổi dữ liệu, `saveReturn`, `findOverdue`, và hai phép thử đồng thời của Task 09 thành test tự động (20 người tranh cuốn cuối cùng; một student mượn 10 sách cùng lúc không vượt giới hạn 3).
- **An toàn:** tên database phải kết thúc bằng `_test` nên không thể xóa nhầm `library_db`; thiếu `library_test` thì test bị bỏ qua và in lý do. Đã kiểm tra `library_db` vẫn nguyên (4 sách, 4 loan) sau khi chạy.
- **Kết quả:** `mvn test` = **115 test, 0 failure, 0 error, 0 skipped** (104 cũ + 11 mới). Lần chạy đầu tiên pass cả 11.
- **Mutation check (làm tay, 4 lần, đã khôi phục):** bỏ kiểm tra giới hạn trong repository → 2 test fail; **bỏ `FOR UPDATE` (khóa dòng member) → test race fail (nhận 10 loan thay vì 3)** — tức là test tự động bắt được đúng lỗi race đã sửa ở Task 09; bỏ điều kiện `available_copies > 0` → 2 test fail; bỏ `rollback()` tường minh → **test vẫn pass** (mutant tương đương: đóng kết nối không commit cũng hủy thay đổi), nên test này không chứng minh được rollback tường minh.
- **Coverage (JaCoCo) sau khi có test tích hợp:** từ 47,7% lên **70,9% số dòng (470/663)**; `repository.jdbc` từ 0% lên 84,7% (150/177); `exception` 100%. Vẫn **0%:** `Main`, `ApiMain`, `ConsoleMenu`, `ConsoleIO`, `DatabaseConnection`.
- **Giới hạn:** test phụ thuộc một MySQL local và quyền do học viên cấp (không chạy được ở máy khác nếu thiếu `library_test`, khi đó bị bỏ qua chứ không báo pass); race test chỉ chạy với 10–20 luồng, không chứng minh không bao giờ có race; chưa test rollback khi lỗi ở giữa giao dịch (ví dụ ngắt kết nối); chưa test `DatabaseConnection`; Mentor chưa xem phần bổ sung này.

#### 7. Evidence
- `evidence/task-06/01-mvn-test-all-pass.png`, `02-test-inventory.png`, `03-mutation-check.png`, `04-lsp-test-code.png` (render từ output/source thật, không phải ảnh IDE).
- Text: `mvn-test-output.txt`, `test-summary.txt`, `test-inventory.txt`, `mutation-check.txt`.
- Bổ sung (6b): `evidence/task-06/mvn-test-output-with-integration.txt`, `test-summary-with-integration.txt`, `integration-mutation-check.txt`; coverage: `evidence/coverage/coverage-summary-with-integration.txt`, `02-jacoco-report-with-integration.png`, `jacoco-with-integration.xml`.
- Tài liệu: `docs/TESTING.md`.
- Source: `src/test/java/com/library/**`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Skill được áp dụng, ghi rõ | Java Testing – Verified |
| Nội dung thực hiện và kết quả | Mục 4, 5, 6 – Verified |
| Evidence | Có – Verified |
| Source code liên quan | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending

---

## TASK 07: REST API (bổ sung sau Task 06)

#### 1. Original Requirement
Thêm API cho project (project trước đó chỉ có giao diện console). Đây là task bổ sung ngoài 6 task chính; không đổi trạng thái của Task 01–06.

#### 2. Skill Applied
Java SE (HTTP, JSON, xử lý lỗi) và Software Design (thêm lớp giao diện mới mà không sửa nghiệp vụ).

#### 3. Objective
Cho phép đăng ký member, thêm/tìm sách, mượn, trả, xem quá hạn qua HTTP/JSON, dùng đúng các service hiện có.

#### 4. Work Performed
- Package mới `com.library.api` (`ApiServer`, `Json`) và `com.library.api.dto` (7 DTO) và `ApiMain` (cửa vào thứ hai). Không sửa file Java nào của Task 01–06; `pom.xml` thêm Gson 2.10.1 và một execution `api` cho `exec:java`. (Đúng tại thời điểm Task 07; Task 09 sau đó có sửa `LoanRepository`, `JdbcLoanRepository`, `BorrowServiceImpl` để vá lỗi race, xem Task 09.)
- 7 endpoint, ánh xạ exception → mã HTTP (400/404/409/405/500) trong `ApiServer.statusOf`.
- 19 test gọi HTTP thật trên cổng trống với repository giả; chạy thật với MySQL bằng `curl`.

#### 5. Implementation Details
| Thành phần | Nội dung |
|---|---|
| `api/ApiServer.java` | `HttpServer` của JDK, chỉ dùng interface service + domain + exception; nghe `127.0.0.1` |
| `api/dto/*Dto.java` (7 file) | request/response dạng record, mỗi dạng JSON một file; JSON không phụ thuộc trực tiếp vào domain. DTO chỉ dùng ở tầng API (giải thích ở `docs/ARCHITECTURE.md` mục 8) |
| `ApiMain.java` | composition root thứ hai (wiring giống `Main`); nạp driver MySQL tường minh |
| `docs/API.md` | endpoint, mã lỗi, thiết kế, giới hạn |

#### 6. Results
- `mvn test`: khi hoàn thành Task 07 là 88 test (69 cũ + 19 mới); sau Task 08 và 09 là **104 test, 0 failure, 0 error** (xem Task 08, 09). API sau đó được bổ sung API key (Task 08) và thread pool (Task 09); `docs/API.md` mô tả bản hiện tại.
- Chạy thật với MySQL: đăng ký student, thêm sách, mượn 3 cuốn, cuốn thứ 4 bị 409; trả đúng hạn phạt 0.00; trả lần hai 409; trả loan quá hạn của seed (trả ngày 2026-12-10, trễ 16 ngày) phạt 16000.00; lỗi 400/404/405 đúng như thiết kế; kiểm tra nhất quán `available_copies` đều OK.
- Mutation thủ công 2 lần (đổi 409→400: 3 test fail; làm lộ message lỗi 500: 1 test fail), khôi phục xong 88/88 pass.
- Một lỗi gặp khi chạy thật và đã sửa: dưới `mvn exec:java`, handler thread báo "No suitable driver"; sửa bằng `Class.forName` ở `ApiMain`. Unit test không bắt được lỗi này vì dùng repository giả.
- **Giới hạn:** không có đăng nhập/phân quyền (chỉ localhost); không phân trang, không `PUT`/`DELETE`; không có performance hay concurrency test; không test `ApiMain`; test với MySQL thật chỉ làm bằng tay; ảnh evidence là render từ output thật, không phải ảnh chụp công cụ; Mentor chưa xác nhận yêu cầu có API hay không và phạm vi API.

#### 7. Evidence
- `evidence/task-07/01-api-register-add-borrow.png`, `02-api-return-overdue-errors.png`, `03-api-tests-pass.png`, `04-listen-and-db-consistency.png`.
- Text: `api-demo.sh`, `api-demo-output.txt`, `mvn-test-output.txt`, `test-summary.txt`, `mutation-check.txt`, `listen-address.txt`, `db-consistency.txt`.
- Tài liệu: `docs/API.md`. Source: `src/main/java/com/library/api/`, `ApiMain.java`, `src/test/java/com/library/api/`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Có API hoạt động | Verified: chạy thật với MySQL (output trong evidence) |
| Không phá chức năng cũ | Verified: 69 test cũ vẫn pass; lúc đó không sửa file Java cũ (sau này Task 09 có sửa, xem trên) |
| Test | Verified: 19 test mới + mutation check |
| Evidence và source | Có – Verified |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending

---

## TASK 08: SECURITY (bổ sung theo phản hồi của Mentor)

#### 1. Original Requirement
Mentor nhắc project cần quan tâm tới security. Task bổ sung ngoài 6 task chính.

#### 2. Skill Applied
Security (xác thực, kiểm tra đầu vào, chống injection, xử lý secret và lỗi), Java Testing.

#### 3. Objective
API không còn mở cho mọi người; đầu vào độc hại bị chặn hoặc chỉ được xem như dữ liệu; không lộ thông tin nội bộ; ghi rõ những gì chưa bảo vệ được.

#### 4. Work Performed
- API key bắt buộc (`X-API-Key`, so sánh thời gian không đổi), key lấy từ biến môi trường `LIBRARY_API_KEY` hoặc tạo ngẫu nhiên cho mỗi lần chạy; key ngắn hơn 16 ký tự thì server không khởi động.
- Giới hạn body 16 KiB (413), chỉ nhận JSON (415), giới hạn độ dài từng trường bằng kích thước cột DB (400), header `nosniff` và `no-store`, lỗi nội bộ chỉ trả "Internal server error".
- Rà soát SQL: không có `createStatement`; mọi giá trị người dùng đi qua `?`.
- 15 test `ApiSecurityTest`, 4 lần mutation check, chạy thật trên MySQL (script `security-demo.sh`).

#### 5. Implementation Details
| Thành phần | Nội dung |
|---|---|
| `api/ApiServer.java` | xác thực, giới hạn, header, ánh xạ lỗi |
| `ApiMain.java` | lấy key từ môi trường, tạo key ngẫu nhiên khi thiếu |
| `ApiSecurityTest.java` | 15 test gọi HTTP thật |
| `docs/SECURITY.md` | bảng rủi ro, biện pháp, evidence và giới hạn |

#### 6. Results
- 15 test bảo mật pass; mutation check: tắt auth làm 4 test fail, so khớp key theo tiền tố 1 fail, bỏ giới hạn body 1 fail, bỏ kiểm độ dài 1 fail; sau khi khôi phục 104/104 pass.
- Trên MySQL thật: thiếu hoặc sai key cho 401 (kể cả path lạ); `' OR '1'='1` trả `[]`; `'; DROP TABLE book; --` không làm mất bảng nào (đủ 6 bảng) và được lưu như text thường; `<script>` trong tên được trả về dạng escape trong JSON; body quá lớn 413; text/plain 415; title 300 ký tự 400.
- Không tìm thấy key demo trong file nào của project hay trong log server.
- **Giới hạn (nói thẳng):** không HTTPS; một key dùng chung, không user/role, không audit log; không giới hạn tần suất thử key; key được in ra console khi tự tạo; mật khẩu DB lưu text thường trong file local bị gitignore; thư viện chưa quét lỗ hổng; `%`/`_` trong tìm kiếm không escape; chưa ai ngoài học viên review; không dùng công cụ quét bảo mật.

#### 7. Evidence
- `evidence/task-08/01-security-auth-and-injection.png`, `02-security-input-limits.png`, `03-security-tests-and-mutations.png`, `04-db-after-attacks.png` (render từ output thật, không phải ảnh chụp công cụ).
- Text: `security-demo.sh`, `security-demo-output.txt`, `db-after-attacks.txt`, `mutation-check.txt`, `mvn-test-output.txt`, `test-summary.txt`.
- Tài liệu: `docs/SECURITY.md`, `docs/SECURITY_VN.md`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Có biện pháp bảo mật cụ thể | Verified (xác thực, giới hạn đầu vào, injection, lỗi) |
| Có test và evidence | Verified (15 test, chạy thật trên MySQL) |
| Nêu rõ phần chưa làm | Có – trong mục 6 và `docs/SECURITY.md` |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending

---

## TASK 09: PERFORMANCE & CONCURRENCY TESTING (bổ sung theo phản hồi của Mentor)

#### 1. Original Requirement
Mentor nhắc project cần test performance. Task bổ sung ngoài 6 task chính.

#### 2. Skill Applied
Java Testing (kiểm thử hiệu năng và đồng thời), Database Design (index, EXPLAIN).

#### 3. Objective
Đo tốc độ SQL và API với dữ liệu lớn, thử các tình huống đồng thời trên MySQL thật, sửa những lỗi đo được và ghi rõ những gì chưa đo.

#### 4. Work Performed
- Nạp 10.004 sách, 20.003 member, 500.004 loan vào `library_db`; đo đúng câu SQL của repository bằng `PerfSql.java` (EXPLAIN + trung vị 30 lần), sau đó tạo lại database từ `schema.sql` và `seed.sql`.
- Đo tải API (`ApiLoad.java`): 1, 10, 50 client.
- Thử đồng thời: 30 member mượn cuốn cuối cùng; một student gửi 10 yêu cầu mượn cùng lúc.

#### 5. Implementation Details
| Thành phần | Nội dung |
|---|---|
| `evidence/task-09/PerfSql.java`, `ApiLoad.java` | công cụ đo (ngoài `src/`) |
| `api/ApiServer.java` | thêm thread pool 16 worker |
| `repository/LoanRepository.java`, `repository/jdbc/JdbcLoanRepository.java`, `service/impl/BorrowServiceImpl.java` | sửa race giới hạn mượn: khóa dòng member + đếm loan trong transaction |
| `docs/PERFORMANCE.md` | số liệu, phát hiện và giới hạn |

#### 6. Results
- **Phát hiện 1 (đính chính Task 02):** truy vấn quá hạn mất 80 ms vì quét toàn bảng; `idx_loan_due_date` không được dùng (gần như mọi loan có `due_date < hôm nay`). Index ghép `(return_date, due_date)` giảm còn 3,8 ms. **Sau đó đã áp dụng vào `schema.sql`** (đo lại 4,3 ms, xem mục 6b của Task 02) và ghi vào `docs/DATABASE_DESIGN*.md`.
- **Phát hiện 2:** `HttpServer` mặc định xử lý từng request một; thêm pool 16 thread: tìm sách với 10 client từ 247 lên 1237 req/s, p95 với 50 client từ 1086 ms xuống 43 ms.
- **Phát hiện 3 (lỗi thật, trong code Task 03):** một Student (giới hạn 3) gửi 10 yêu cầu mượn đồng thời và nhận 9 loan (database có 9 loan chưa trả). Đã sửa bằng cách kiểm lại giới hạn trong transaction sau khi khóa dòng member; chạy lại 3 lần: mỗi lần đúng 3 thành công, 7 bị từ chối. Cuốn cuối cùng: 30 người mượn cùng lúc, đúng 1 thành công (trước và sau khi sửa).
- Sửa lỗi này đổi chữ ký `LoanRepository.saveBorrow(loan, maxActiveLoans)`, nên Task 03 (đã commit) có thay đổi; thêm 1 unit test kiểm service truyền đúng giới hạn của Member. Tổng **104 test, 0 failure**.
- **Giới hạn:** số liệu từ một máy, một lần chạy; script chạy tay, không nằm trong `mvn test`; race chỉ được chứng minh bằng phép thử trên MySQL thật (không có test tự động); chưa có connection pool; `GET /books` và `/loans/overdue` vẫn không phân trang (trả 1,1 MB và 555 KB ở quy mô thử); chưa thử soak test hay nhiều user khác nhau; chưa thử các race khác (ví dụ hai lần trả cùng một loan).

#### 7. Evidence
- `evidence/task-09/01-sql-timing-and-explain.png`, `02-api-load-before-after.png`, `03-member-limit-race-before-fix.png`, `04-race-after-fix.png` (render từ output thật).
- Text: `sql-timing-before-index-fix.txt`, `sql-timing-after-index-fix.txt`, `api-load-baseline.txt`, `api-load-after.txt`, `concurrency-probe-before-fix.txt`, `concurrency-probe-after-fix.txt`, `member-limit-race-sql-before-fix.txt`, `member-limit-race-sql-after-fix.txt`, `PerfSql.java`, `ApiLoad.java`.
- Tài liệu: `docs/PERFORMANCE.md`, `docs/PERFORMANCE_VN.md`.

#### 8. Requirement Verification
| Yêu cầu | Kết quả |
|---|---|
| Có test performance | Verified: SQL (EXPLAIN + thời gian) và API (thông lượng, độ trễ) |
| Test đồng thời | Verified: hai phép thử trên MySQL thật, một lỗi thật được tìm thấy và sửa |
| Không phá chức năng cũ | Verified: 104 test pass; demo API chạy lại sau khi sửa |
| Nêu rõ phần chưa làm | Có – mục 6 |

#### 9. Mentor Review
- Review Status: Pending
- Mentor Feedback: (chưa có)
- Confirmation Status: Pending

---

## SKILL SELECTION (lý do chọn skill)

Đề Mock yêu cầu tối thiểu 5 task, mỗi task gắn với một skill. Project chọn **6 skill chính** (Task 01–06) và làm thêm 3 task (Task 07–09) theo phản hồi của Mentor. Mỗi skill được chọn vì project Library Management System thật sự cần nó, không chọn chỉ để đủ số lượng.

#### 1. Vì sao 6 skill này, theo thứ tự này
Thứ tự đi từ thiết kế đến sản phẩm rồi đến cải tiến và kiểm chứng; mỗi task dùng kết quả của task trước:
`Software Design → Database Design → Java SE → SOLID → Design Patterns → Java Testing`

| Task | Skill | Vì sao chọn cho project này | Áp dụng ở đâu | Kết quả có thể kiểm |
|---|---|---|---|---|
| 01 | Software Design | Cần quyết định cấu trúc trước khi viết code: tách giao diện, nghiệp vụ, truy cập dữ liệu để về sau đổi được từng phần (về sau thật sự thêm API mà không sửa nghiệp vụ) | Phân tầng `app` → `service` → `repository`, `domain` ở giữa; quy tắc import | `docs/ARCHITECTURE.md`, `evidence/task-01/dependency-check.txt` |
| 02 | Database Design | Dữ liệu thư viện có quan hệ rõ (sách – tác giả nhiều–nhiều, member – loan) và cần ràng buộc toàn vẹn ở database | 6 bảng, PK/FK/UNIQUE/CHECK, `DECIMAL` cho tiền phạt, ERD, index | `database/schema.sql`, `docs/DATABASE_DESIGN.md`, `evidence/task-02/` |
| 03 | Java SE | Là phần cốt lõi của đề Java Phase 1: OOP, exception, JDBC, transaction; nơi các luật mượn/trả thực sự chạy | `Member` trừu tượng với `Student`/`Teacher`, exception riêng, `PreparedStatement`, transaction mượn/trả | `evidence/task-03/` (demo chạy trên MySQL) |
| 04 | SOLID Principles | Có code thật của Task 03 để rà soát; chỉ sửa chỗ thật sự vi phạm (SRP, DIP) và ghi rõ chỗ chưa đạt | `ConsoleIO` tách khỏi `ConsoleMenu`, `ConnectionProvider` | `docs/SOLID_REVIEW.md`, `evidence/task-04/` (hành vi không đổi) |
| 05 | Software Design Patterns | Lỗ hổng OCP còn lại sau Task 04 (hằng số phạt chung, các khối `switch`) là chỗ Strategy và Factory giải quyết trực tiếp | `FineStrategy`, `MemberFactory`, `FineStrategyFactory`; không dùng Builder vì không cần | `docs/DESIGN_PATTERNS.md`, `evidence/task-05/` (thêm loại member mới không sửa lớp cũ) |
| 06 | Java Testing | Cần bằng chứng rằng luật nghiệp vụ đúng và không hỏng khi sửa code (sau Task 04 và 05 đã có nhiều thay đổi) | JUnit 5, repository giả, `Clock` cố định, test LSP, mutation check | `docs/TESTING.md`, `evidence/task-06/` |

#### 2. Task bổ sung theo phản hồi của Mentor (Task 07–09)
| Task | Skill | Vì sao chọn | Kết quả |
|---|---|---|---|
| 07 | Java SE / Software Design | Mentor nhắc cần có API; kiến trúc phân tầng cho phép thêm cửa vào thứ hai mà không sửa nghiệp vụ | `docs/API.md`, `evidence/task-07/` |
| 08 | Security | Mentor nhắc security; API vừa mở ra nên cần xác thực, giới hạn đầu vào và chống injection | `docs/SECURITY.md`, `evidence/task-08/` |
| 09 | Java Testing (performance, concurrency) | Mentor nhắc test performance; cùng lúc tìm ra và sửa một lỗi race thật | `docs/PERFORMANCE.md`, `evidence/task-09/` |

Hai cập nhật sau Task 09 được ghi vào đúng skill của chúng: index ghép (Database Design, Task 02 mục 6b) và test tích hợp JDBC (Java Testing, Task 06 mục 6b).

#### 3. Điều chưa làm
- Chưa có skill riêng cho DevOps/CI, frontend hay quản lý cấu hình; project là ứng dụng console và API cục bộ nên không nằm trong phạm vi.
- Mỗi skill ở mức vừa đủ cho một project nhỏ; chưa phải đánh giá chuyên sâu. Mentor chưa xác nhận skill nào (xem cột Mentor Confirmation ở bảng Summary).

---

## TECHNOLOGY CHOICES AND RATIONALE (lý do chọn công nghệ)

Phần này giải thích vì sao project dùng các công nghệ dưới đây và cái giá phải trả khi chọn chúng.

#### 1. Bộ công nghệ chính

| Công nghệ | Vì sao chọn cho project này | Đánh đổi và phương án khác | Dùng ở đâu |
|---|---|---|---|
| **Java 17** (đang chạy 17.0.9) | Bản LTS; đề Mock là Java Phase 1; có `record` và `HttpClient` chuẩn dùng cho `Dtos` và test API mà không cần thư viện | Chưa so sánh với Java 21; không dùng tính năng mới hơn 17 | toàn project |
| **Maven 3.9** | Chuẩn phổ biến, khai báo dependency và chạy test/coverage bằng một lệnh (`mvn test`); chạy offline được sau lần tải đầu | Gradle nhanh hơn ở project lớn nhưng không cần cho project này | `pom.xml` |
| **MySQL 8.2 + InnoDB** | Cần database quan hệ có PK/FK/UNIQUE/CHECK và transaction cho quan hệ sách – member – loan; học viên đã có MySQL và Workbench để chụp ERD | Không chọn NoSQL vì dữ liệu có quan hệ rõ và cần ràng buộc toàn vẹn; PostgreSQL cũng phù hợp nhưng không so sánh | `database/schema.sql` |
| **JDBC thuần** (mysql-connector-j 8.4.0), không Hibernate/JPA | Mục tiêu học: thấy trực tiếp SQL, `PreparedStatement`, transaction (`setAutoCommit`, commit/rollback) và chống SQL injection; phạm vi project nhỏ nên ORM không cần thiết | Phải tự viết SQL và ánh xạ dòng → đối tượng (nhiều code lặp); chưa có connection pool (mỗi truy vấn mở một kết nối, đo được khoảng 1 ms); Hibernate/JPA sẽ ngắn hơn nhưng che mất phần học chính | `repository/jdbc` |
| **JUnit 5** (5.10.2) | Chuẩn của Java; có test tham số hóa dùng cho LSP trên mọi lớp con `Member` | Không dùng TestNG vì không có nhu cầu riêng | `src/test` |
| **Kiến trúc phân tầng** (app → service → repository, domain ở giữa) | Tách nghiệp vụ khỏi giao diện và database: đổi giao diện (console → API) hoặc test service bằng repository giả mà không sửa nghiệp vụ. Đã chứng minh ở Task 07 (API tái dùng nguyên service) và Task 06 (69 test không cần MySQL) | Nhiều file/interface hơn so với viết gộp; với app rất nhỏ là hơi nhiều lớp | `com.library.*` |

#### 2. Công nghệ bổ sung trong quá trình làm (Task 05–09)

| Công nghệ | Vì sao chọn | Đánh đổi và phương án khác |
|---|---|---|
| **Strategy + Factory** (Task 05) | Xóa hằng số phạt dùng chung và các khối `switch` theo loại member; thêm loại mới không sửa lớp cũ (chứng minh bằng `OcpProof`) | Thêm vài lớp nhỏ; **không dùng Builder** vì các lớp chỉ có 4–6 trường |
| **Repository giả trong bộ nhớ + `Clock` cố định**, không Mockito | Giả hoạt động như database nhỏ nên test kiểm tra kết quả chứ không kiểm tra lời gọi method; ngày tháng lặp lại được | Fake không phải database thật nên không bắt được lỗi SQL hay race (lỗi race Task 09 chỉ lộ khi chạy MySQL thật) |
| **`HttpServer` của JDK** cho API | Không thêm framework; hợp với phạm vi "Java + JDBC thuần", ít thứ để giải thích | Phải tự viết routing, parse path, mã lỗi (code dài hơn Spring); không có validation, bảo mật, pagination có sẵn. Spring Boot là lựa chọn hợp lý hơn nếu project lớn lên |
| **Gson 2.10.1** | Thư viện JSON nhỏ, một dependency; Gson tự escape `<` `>` nên giảm rủi ro XSS | Jackson mạnh và phổ biến hơn với Spring; không so sánh hiệu năng. Gson chưa được quét lỗ hổng |
| **API key qua `X-API-Key`** (Task 08) | Cách xác thực đơn giản nhất che được API khỏi người lạ; key lấy từ biến môi trường nên không vào git | Một key chung, không có user/role, không audit, không HTTPS: chỉ hợp cho chạy local. JWT/OAuth2 phù hợp khi có nhiều người dùng |
| **Thread pool 16 worker** (Task 09) | `HttpServer` mặc định xử lý từng request một; đo được 247 → 1237 req/s | Con số 16 là chọn thử, chưa tối ưu theo tải |
| **JaCoCo 0.8.12** | Cho con số coverage thật thay vì nói "chưa đo"; chỉ đo, không ép mức tối thiểu | Coverage chỉ cho biết dòng đã chạy, không cho biết kiểm tốt; vì vậy vẫn giữ mutation check làm tay |

#### 3. Khi nào các lựa chọn này không còn phù hợp (nói thẳng)
- **Nhiều người dùng hoặc tải lớn:** cần connection pool (ví dụ HikariCP), phân trang, index ghép cho truy vấn quá hạn (đã đo: 80 ms → 3,8 ms), và rất có thể chuyển sang Spring Boot cho API.
- **Nhiều bảng và quan hệ hơn:** JDBC thuần sẽ lặp code nhiều; lúc đó JPA/Hibernate hoặc jOOQ đáng cân nhắc.
- **Cần đăng nhập thật:** API key dùng chung phải thay bằng xác thực theo từng user và HTTPS.
- **Muốn đảm bảo luật tầng và transaction:** nên thêm test tích hợp với database thật (xem `docs/TEST_STRATEGY.md`).

#### 4. Tài liệu liên quan
`docs/ARCHITECTURE.md` (tầng), `docs/DATABASE_DESIGN.md` (MySQL), `docs/DESIGN_PATTERNS.md` (Strategy/Factory), `docs/TESTING.md` và `docs/TEST_STRATEGY.md` (test), `docs/API.md`, `docs/SECURITY.md`, `docs/PERFORMANCE.md`.

---

## FINAL REQUIREMENT VERIFICATION

Kiểm tra lại ngày 2026-12-10 (sau Task 07–09), output trong `evidence/final-check-2026-12-10.txt` (bản kiểm ngày 2026-12-08 vẫn ở `evidence/final-check.txt`). Cột "Kết quả" chỉ ghi Verified khi có bằng chứng kiểm được; phần phụ thuộc Mentor ghi rõ là chưa có.

| # | Yêu cầu của bài Mock | Kết quả | Bằng chứng / ghi chú |
|---|---|---|---|
| 1 | Tự xây dựng một project Java thực tế | Verified | Library Management System, 66 file Java (gồm test), chạy được trên MySQL (console và REST API) |
| 2 | Tối thiểu 5 task (mục tiêu 6) | Verified | 9 task (6 task chính + 3 task bổ sung theo phản hồi của Mentor), mục Summary và 9 section đầy đủ |
| 3 | Tối thiểu 5 skill khác nhau (mục tiêu 6) | Verified | 6 skill chính: Software Design, Database Design, Java SE, SOLID, Design Patterns, Java Testing; thêm Security (Task 08) |
| 4 | Mỗi task ghi rõ skill, nội dung thực hiện, kết quả | Verified | Cả 9 task có đủ 9/9 mục (đếm tự động) |
| 5 | Evidence cho từng task | Verified (có lưu ý) | 2/5/4/4/5/4/4/4/4 ảnh cho task 01–09 (cộng 2 ảnh coverage) cùng file text. Ảnh Workbench (task-02) là chụp thật; các ảnh còn lại render từ output thật của lệnh, không phải ảnh IDE |
| 6 | Source code | Verified | Git repo `main`, 19 commit, đã push; `db.properties` chưa từng bị track và mật khẩu DB cùng key demo không có trong **toàn bộ lịch sử** commit (repo hiện ở chế độ PUBLIC) |
| 7 | Chạy / test được | Verified | `mvn test`: 115 test (70 nghiệp vụ + 34 API/bảo mật + 11 tích hợp JDBC trên `library_test`), 0 failure; demo chạy trên MySQL ở Task 03–05, API ở Task 07, bảo mật ở Task 08, tải và đồng thời ở Task 09 |
| 8 | Có documentation | Verified | `README.md`, `docs/` (9 chủ đề, mỗi chủ đề có bản `_VN`: ARCHITECTURE, DATABASE_DESIGN, SOLID_REVIEW, DESIGN_PATTERNS, TESTING, API, SECURITY, PERFORMANCE, TEST_STRATEGY) |
| 9 | **Mentor review và xác nhận** | **CHƯA CÓ** | Cả 9 task đang Pending. Chỉ Mentor mới điền; không tự xác nhận |

### Giới hạn còn lại của project (nói thẳng khi trình bày)
- Console UI, `Main`, `ApiMain`, `DatabaseConnection` không có test tự động (0%). JDBC/SQL/transaction/đồng thời đã có 11 test tích hợp trên `library_test` (84,7% số dòng của `repository.jdbc`); rollback tường minh chưa được chứng minh bằng test. Coverage tổng (JaCoCo): 70,9% số dòng (`evidence/coverage/`).
- Phạt Teacher 500 VND/ngày là quy tắc do dự án chọn, chưa được Mentor xác nhận.
- Chưa có demo end-to-end cho loan quá hạn của Teacher (chỉ có unit test và `OcpProof`).
- Menu nhập `categoryId` dạng số; tác giả/thể loại chưa quản lý từ Java.

---

Mỗi task khi hoàn thành sẽ có đủ 9 mục: Original Requirement, Skill Applied, Objective, Work Performed, Implementation Details, Results, Evidence, Requirement Verification, Mentor Review.
