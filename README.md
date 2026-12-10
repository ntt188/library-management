# Library Management System

Console application quản lý thư viện, làm cho bài Mock cuối kỳ Java Phase 1.
Chức năng: quản lý sách, quản lý member (Student / Teacher), mượn / trả sách, tính phạt trễ hạn theo loại member, danh sách sách quá hạn.

**Source code:** https://github.com/ntt188/library-management (branch `main`)

## Tech stack
Java 17 · Maven · MySQL 8 (JDBC thuần, không Hibernate/JPA) · JUnit 5 · JaCoCo · REST API bằng `HttpServer` của JDK + Gson (Task 07–09). Lý do chọn: mục "Technology choices" trong `TASK_COMPLETION_REPORT.md`.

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
4. **Chạy test:**
```bash
mvn test
```
104 test không cần MySQL. 11 test tích hợp JDBC cần thêm một database riêng `library_test`: nhờ quản trị viên MySQL chạy một lần `database/create_test_db.sql` (tài khoản `library_user` không tự tạo được). Không có `library_test` thì 11 test này **bị bỏ qua** (không báo lỗi) và `mvn test` vẫn pass. Báo cáo coverage: `target/site/jacoco/index.html`.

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
Có thêm cửa vào thứ hai: `ApiMain` → `api` (ApiServer) → cùng các `service` ở trên (xem `docs/API.md`).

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
| 07 | REST API (bổ sung) | HTTP API trên cùng service, 19 test gọi HTTP thật | `docs/API.md` |
| 08 | Security (bổ sung) | API key, giới hạn đầu vào, thử SQL injection trên MySQL thật, 15 test | `docs/SECURITY.md` |
| 09 | Performance / concurrency (bổ sung) | EXPLAIN trên 500k loan, tải API, tìm và sửa lỗi race giới hạn mượn | `docs/PERFORMANCE.md` |
| – | Chiến lược test (tổng hợp) | các tầng test, bản đồ rủi ro → test, phần chưa test | `docs/TEST_STRATEGY.md` |

Mỗi file trong `docs/` có bản tiếng Việt tương ứng (`*_VN.md`, ví dụ `docs/SOLID_REVIEW_VN.md`); bản tiếng Anh là bản gốc.

## Chạy REST API (Task 07–09)
API dùng chung database và nghiệp vụ với console app, nên làm xong bước 1–2 của mục "Chạy project" ở trên trước. Cần **hai tab terminal**: một tab chạy server, một tab để gọi thử.

**Tab 1: chạy server** (chọn một trong hai cách)
```bash
mvn exec:java@api
```
Cách này không cần cấu hình: server tạo một key ngẫu nhiên và in ra màn hình (`Key for this run only: ...`). Copy key đó.

Muốn key cố định để dễ demo:
```bash
LIBRARY_API_KEY=demo-local-key-1234 mvn exec:java@api
```
`demo-local-key-1234` chỉ là ví dụ cho máy cá nhân (ít nhất 16 ký tự). Server chỉ nghe ở `127.0.0.1` nên không ai gọi được từ ngoài; không dùng key này ở nơi khác. Tab này bị server giữ cho tới khi bấm `Ctrl+C`.

**Tab 2: gọi thử.** Biến môi trường chỉ có tác dụng trong tab đã đặt nó, nên ở tab này hãy dán key vào thẳng lệnh (thay `<KEY>`):
```bash
curl -H "X-API-Key: <KEY>" http://127.0.0.1:8080/api/books
```
Kết quả mong đợi: một danh sách JSON các sách. Gọi không có header `X-API-Key` hoặc key sai thì nhận `401`.

Mượn một cuốn sách (đổi dữ liệu trong database):
```bash
curl -X POST -H "X-API-Key: <KEY>" -H 'Content-Type: application/json' -d '{"memberId":1,"bookId":2}' http://127.0.0.1:8080/api/loans
```
Các lệnh mượn và trả làm thay đổi database; muốn về dữ liệu ban đầu thì chạy lại `database/schema.sql` rồi `database/seed.sql`.

Danh sách endpoint, mã lỗi và giới hạn: `docs/API.md`. Bảo mật: `docs/SECURITY.md`. Hiệu năng và đồng thời: `docs/PERFORMANCE.md`.

## Kiểm thử
Tổng cộng 115 test: 70 test nghiệp vụ, 34 test API/bảo mật và 11 test tích hợp JDBC. 11 test cuối cần database riêng `library_test` (tạo một lần bằng `database/create_test_db.sql`); thiếu thì chúng bị bỏ qua và `mvn test` vẫn pass. Chiến lược test: `docs/TEST_STRATEGY.md`. Các file trong `docs/` đều có bản `*_VN.md` tương ứng.

Báo cáo từng task và bảng đối chiếu yêu cầu: `TASK_COMPLETION_REPORT.md`. Lý do chọn skill và công nghệ: các mục "Skill selection" và "Technology choices" trong báo cáo đó. Bằng chứng: `evidence/task-01` … `task-09`.

## Giới hạn đã biết
- Test tự động không bao gồm console UI, `Main`, `ApiMain`, `DatabaseConnection` (kiểm bằng chạy demo). JDBC, transaction và đồng thời đã có test tích hợp nhưng chỉ chạy khi có `library_test`; lời gọi `rollback()` tường minh chưa được test nào chứng minh.
- Coverage đo bằng JaCoCo: 70,9% số dòng (logic nghiệp vụ và API 93–100%, JDBC 84,7% nhờ test tích hợp; console, `Main`, `ApiMain`, `DatabaseConnection` là 0%). Xem `docs/TEST_STRATEGY.md`.
- Menu nhập `categoryId` dạng số; tác giả và thể loại chưa quản lý được từ Java (chỉ có trong DB).
- Ảnh trong `evidence/` (trừ ảnh Workbench ở task-02) là ảnh render từ output thật của lệnh, không phải ảnh chụp IDE.
- API: một key dùng chung, không có user/role, không HTTPS (chỉ localhost); chưa phân trang; chưa có connection pool (xem `docs/SECURITY.md`, `docs/PERFORMANCE.md`).
- Mentor Review / Confirmation: chưa có (chỉ Mentor điền).
