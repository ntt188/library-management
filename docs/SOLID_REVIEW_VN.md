# SOLID Review (Task 04) – bản tiếng Việt

> Bản dịch của [SOLID_REVIEW.md](SOLID_REVIEW.md). Thuật ngữ kỹ thuật, tên file, tên class, đường dẫn và số dòng giữ nguyên. Nếu hai bản khác nhau thì bản tiếng Anh là bản gốc.

Đường dẫn tính từ `src/main/java/com/library/`. Số dòng lấy từ commit của Task 04.
Evidence của refactor: `evidence/task-04/refactor.diff`, `refactor-diffstat.txt`, `behaviour-comparison.txt`.

Trạng thái nguyên tắc: **Refactored** = đã sửa ở Task 04 · **Already met** = đã đúng ở code Task 03, giữ nguyên · **Partly met** = còn thiếu, có kế hoạch sửa.

| Principle | Trạng thái | Vị trí trong code | Điều nó thể hiện |
|---|---|---|---|
| **S** – Single Responsibility | Refactored | `app/ConsoleIO.java:8` và `app/ConsoleMenu.java:17` | Trước đây `ConsoleMenu` vừa điều phối menu **vừa** đọc/in/parse số. Giờ `ConsoleIO` chỉ làm việc với console; `ConsoleMenu` chỉ ánh xạ lựa chọn thành hành động. |
| **S** | Refactored | `domain/Member.java:32` `hasReachedLimit`, `:37` `dueDateFrom`; được dùng trong `service/impl/BorrowServiceImpl.java:49,56` | Giới hạn mượn và hạn trả là luật **của một loại member**, nên nằm trong `Member`. Service không còn tự đọc `getMaxBooks()` / `getLoanDays()` rồi tính toán. |
| **O** – Open/Closed | Already met | `app/ConsoleMenu.java:33` (`items.put(...)`), `run()` ở `:43` | Thêm một mục menu mới là thêm một dòng; `run()` không bị sửa. |
| **O** | Already met | `domain/Member.java:9` (abstract), `Student.java`, `Teacher.java` | Luật member mới cho *service* được thêm bằng cách viết subclass mới; `BorrowServiceImpl` không đổi. |
| **O** | ~~Partly met~~ → **Fixed in Task 05** (xem `docs/DESIGN_PATTERNS.md`) | `service/impl/MemberServiceImpl.java:34` và `repository/jdbc/JdbcMemberRepository.java:99` (`switch` theo type); `service/impl/BorrowServiceImpl.java:23` (hằng số `FINE_PER_DAY`) | Thêm loại member thứ ba hoặc luật phạt mới vẫn phải sửa các chỗ này. **Kế hoạch sửa ở Task 05:** Factory để tạo member, Strategy cho tiền phạt. Không làm ngay để tránh trộn Task 04 với Task 05. |
| **L** – Liskov Substitution | Already met (chưa có test) | `domain/Member.java:26` abstract `getMaxBooks`; `Student.java:12`, `Teacher.java:12` | `BorrowServiceImpl` chỉ dùng kiểu `Member`. `Student` hoặc `Teacher` có thể được truyền vào bất cứ đâu cần `Member` và luồng mượn vẫn đúng (đã thấy trong demo với student và teacher của seed). Contract: `getMaxBooks() > 0`, `getLoanDays() > 0`. **Task 06** sẽ thêm test kiểm tra điều này cho mọi subclass. |
| **I** – Interface Segregation | Already met, không đổi | `repository/BookRepository.java:8` (5 method), `MemberRepository.java:8` (4), `LoanRepository.java:9` (5), `service/BookService.java:7` (3), `MemberService.java:7` (2), `BorrowService.java:7` (3) | Các interface nhỏ và mỗi client dùng hết các method của interface nó phụ thuộc. Tôi đã tìm interface "béo" để tách nhưng không thấy, nên không tách chỉ để minh họa ISP. |
| **D** – Dependency Inversion | Refactored | `util/ConnectionProvider.java:10`, `util/DatabaseConnection.java:12`; `repository/jdbc/JdbcLoanRepository.java:24`, `JdbcBookRepository.java:20` | Trước đây các JDBC repository phụ thuộc class cụ thể `DatabaseConnection`. Giờ chúng phụ thuộc interface `ConnectionProvider`; `DatabaseConnection` implements nó. |
| **D** | Already met | `service/impl/BorrowServiceImpl.java:28-30` (repository interfaces + `Clock`), `Main.java:36` (wiring) | Service phụ thuộc repository interfaces, không bao giờ phụ thuộc class JDBC; chỉ `Main` (composition root) tạo object cụ thể. Đã xác nhận bằng `evidence/task-03/dependency-check.txt` và chạy lại ở Task 04. |

## Cập nhật sau Task 05
Chỗ thiếu OCP ở trên đã được đóng ở Task 05: hai khối `switch` và `FINE_PER_DAY` không còn (Strategy + Factory). Số dòng trong bảng tương ứng với commit của Task 04.

## Điều **không** thay đổi (đã kiểm chứng)
Chạy cùng file input trên cùng dữ liệu seed trước và sau refactor cho ra transcript 89 dòng giống hệt (`evidence/task-04/behaviour-comparison.txt`). `mvn test` vẫn pass (lúc đó chỉ có smoke test, đến Task 06 mới có test thật).

## Giới hạn (nói thẳng)
- Refactor nhỏ có chủ đích: code Task 03 đã khá sạch. Chỉ sửa ở chỗ có vấn đề thật (trách nhiệm bị trộn trong `ConsoleMenu`, logic luật nằm sai class, phụ thuộc class cụ thể trong repository).
- Lúc đó chưa có test tự động chứng minh hành vi; bằng chứng "trước = sau" là so sánh demo. Unit test đến ở Task 06.
- OCP chỉ đạt một phần cho đến Task 05.
