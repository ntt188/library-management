# Library Management System

Console application quản lý thư viện, làm cho bài Mock cuối kỳ Java Phase 1.
Chức năng: quản lý sách, quản lý member (Student / Teacher), mượn / trả sách, tính phạt trễ hạn theo loại member, danh sách sách quá hạn.

**Source code:** https://github.com/ntt188/library-management (branch `main`)

## Tech stack
Java 17 · Maven · MySQL 8 (JDBC thuần, không Hibernate/JPA) · JUnit 5

## Chạy project
0. **Lấy code:**
```bash
git clone https://github.com/ntt188/library-management.git
cd library-management
```
1. **Tạo database** (MySQL 8, ví dụ bằng MySQL Workbench hoặc `mysql`): chạy `database/schema.sql` rồi `database/seed.sql`. Cần một MySQL user có quyền trên `library_db`.
2. **Cấu hình kết nối:** copy `src/main/resources/db.properties.example` thành `src/main/resources/db.properties` và điền `db.url`, `db.username`, `db.password`. File này nằm trong `.gitignore`, không commit.
3. **Chạy app:**
```bash
mvn -q exec:java
```
4. **Chạy test** (không cần MySQL):
```bash
mvn test
```

## Quy tắc nghiệp vụ
| | Student | Teacher |
|---|---|---|
| Số sách mượn tối đa | 3 | 5 |
| Thời hạn mượn | 14 ngày | 30 ngày |
| Phạt trả trễ | 1000 VND/ngày | 500 VND/ngày |

Phạt Teacher 500 VND/ngày là lựa chọn của dự án này, chỉnh trong `strategy/TeacherFineStrategy.java`.

## Kiến trúc
```
Main (composition root)
 └─ app          ConsoleMenu, ConsoleIO
     └─ service  interface;  service.impl: luật nghiệp vụ
         ├─ domain      Book, Member (Student, Teacher), Loan
         ├─ strategy    FineStrategy (phạt theo loại member)
         ├─ factory     MemberFactory, FineStrategyFactory
         └─ repository  interface;  repository.jdbc: SQL/JDBC
exception, util (ConnectionProvider, DatabaseConnection)
```
Quy tắc: `domain` không import package khác của project; `service`/`app` không import `repository.jdbc` hay `java.sql`; SQL chỉ nằm trong `repository.jdbc`.

## Skill và task
| Task | Skill | Nội dung chính | Tài liệu |
|---|---|---|---|
| 01 | Software Design | Kiến trúc phân tầng, package, interface | `docs/ARCHITECTURE.md` |
| 02 | Database Design | 6 bảng, PK/FK/UNIQUE/CHECK, ERD, chuẩn hóa | `docs/DATABASE_DESIGN.md`, `database/` |
| 03 | Java SE | OOP, exception, JDBC, transaction, console app | `TASK_COMPLETION_REPORT.md` |
| 04 | SOLID Principles | Refactor SRP / DIP, rà soát 5 nguyên tắc | `docs/SOLID_REVIEW.md` |
| 05 | Software Design Patterns | Strategy (phạt), Factory (tạo Member) | `docs/DESIGN_PATTERNS.md` |
| 06 | Java Testing | 69 unit test JUnit 5, fake repository, Clock cố định | `docs/TESTING.md` |

Mỗi file trong `docs/` có bản tiếng Việt tương ứng (`*_VN.md`, ví dụ `docs/SOLID_REVIEW_VN.md`); bản tiếng Anh là bản gốc.

Báo cáo từng task và bảng đối chiếu yêu cầu: `TASK_COMPLETION_REPORT.md`. Bằng chứng: `evidence/task-01` … `task-06`.

## Giới hạn đã biết
- Test tự động không bao gồm JDBC/SQL, transaction, đồng thời và console UI (kiểm bằng chạy demo).
- Chưa đo coverage.
- Menu nhập `categoryId` dạng số; tác giả và thể loại chưa quản lý được từ Java (chỉ có trong DB).
- Ảnh trong `evidence/` (trừ ảnh Workbench ở task-02) là ảnh render từ output thật của lệnh, không phải ảnh chụp IDE.
- Mentor Review / Confirmation: chưa có (chỉ Mentor điền).
