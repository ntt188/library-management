# Test hiệu năng và đồng thời (Task 09) — bản tiếng Việt

> Bản dịch của `docs/PERFORMANCE.md`. Thuật ngữ kỹ thuật, tên file giữ nguyên tiếng Anh. Nếu có chỗ khác nhau, bản tiếng Anh là bản gốc.

Mọi số liệu đo trên một máy local (MySQL 8.2, Java 17, JDBC, chưa có connection pool). Số liệu cho thấy hành vi tương đối, **không** phải benchmark của phần cứng production.

Công cụ (không thuộc `src/`): `evidence/task-09/PerfSql.java` (đo SQL và `EXPLAIN`) và `evidence/task-09/ApiLoad.java` (tải HTTP và thử đồng thời). Dữ liệu cho test SQL: 10.004 sách, 20.003 member, 500.004 loan (5.001 chưa trả), nạp bằng recursive CTE vào `library_db`, sau đó database được tạo lại từ `schema.sql` và `seed.sql`.

## 1. Tốc độ SQL (`evidence/task-09/sql-timing-before-index-fix.txt`)
Trung vị của 30 lần chạy, đúng câu SQL của repository:
| Truy vấn | Kế hoạch (`EXPLAIN`) | Trung vị |
|---|---|---|
| Kiểm tra ISBN tồn tại (`WHERE isbn = ?`) | `const`, `uq_book_isbn` | 0,18 ms |
| Loan đang mượn của một member | `ref`, `idx_loan_member` | 0,26 ms |
| Tìm sách `title LIKE '%..%'` (10k sách) | `ALL` (quét toàn bảng; `%` đứng đầu không dùng được index) | 3,1 ms |
| **Loan quá hạn** (`return_date IS NULL AND due_date < ?`) | **`ALL` (quét toàn bảng), `idx_loan_due_date` KHÔNG được dùng** | **80 ms** |
| Loan quá hạn với index thử nghiệm `(return_date, due_date)` | `range` trên index mới | **3,8 ms (nhanh khoảng 20 lần)** |

**Phát hiện đính chính một nhận định trước đó:** `docs/DATABASE_DESIGN.md` nói `idx_loan_due_date` phục vụ truy vấn quá hạn. Với 500k dòng thì không: gần như mọi loan đều có `due_date < hôm nay`, nên index đó chọn gần hết bảng và optimizer chọn quét toàn bảng là đúng. Điều kiện chọn lọc thật sự là `return_date IS NULL`. Bỏ `idx_loan_due_date` không đổi gì (79 ms), tạo lại cũng không đổi (80 ms).
Index ghép `(return_date, due_date)` giải quyết được. **Hiện đã nằm trong `schema.sql`** với tên `idx_loan_open_due` (thay cho `idx_loan_due_date`). Đo lại với schema mới trên cùng dữ liệu (`evidence/task-09/sql-timing-after-index-fix.txt`): truy vấn quá hạn **4,3 ms** (`range` trên index mới); đối chứng khi bỏ index 78,6 ms; tạo lại 4,2 ms.
Không thể bỏ index của member và sách để so sánh vì foreign key cần chúng.

Mở một kết nối JDBC tốn khoảng 1 ms; code mở một kết nối cho mỗi truy vấn (không có pool), ổn ở quy mô này nhưng là giới hạn khi tải nặng.

## 2. Thông lượng API (`api-load-baseline.txt`, `api-load-after.txt`)
Bản đầu: `HttpServer` với executor mặc định xử lý request **lần lượt từng cái một**. Độ trễ tăng theo số client đồng thời (`GET /books?title=...`: p50 5 ms với 1 client, 39 ms với 10, thông lượng kẹt quanh 250 req/s, p95 trên 1 giây với 50 client).
Sửa: pool cố định 16 worker thread (`ApiServer.WORKER_THREADS`). Cùng bài test sau khi sửa:
| Request | Client | Trước | Sau |
|---|---|---|---|
| Tìm sách (111 dòng, 12 KB) | 10 | 247 req/s, p50 39 ms | **1237 req/s**, p50 7,7 ms |
| Tìm sách | 50 | 262 req/s, p95 1086 ms | **1289 req/s**, p95 43 ms |
| Danh sách quá hạn (5.001 dòng, 555 KB) | 10 | 11 req/s, p50 871 ms | 72 req/s, p50 130 ms |
| Tất cả sách (10.004 dòng, 1,1 MB) | 10 | 78 req/s | 302 req/s |

Với 1 client không có gì thay đổi (đúng như dự kiến). Các danh sách lớn cho thấy giới hạn thật: **`GET /api/books` và `/api/loans/overdue` không phân trang** và trả mọi dòng (1,1 MB và 555 KB ở đây). Danh sách quá hạn còn bị chặn bởi việc thiếu index ghép ở trên.

## 3. Thử đồng thời trên MySQL thật (`concurrency-probe-*.txt`)
| Phép thử | Kết quả |
|---|---|
| 30 member cùng lúc mượn **cuốn cuối cùng** của một sách | đúng 1 × `201`, 29 × `409`; `available_copies = 0`. Câu `UPDATE ... available_copies > 0` hoạt động. Chạy lại sau khi sửa: giống nhau |
| **Một student (giới hạn 3)** gửi cùng lúc 10 yêu cầu mượn 10 sách khác nhau | **TRƯỚC khi sửa: 9 × `201`; database có 9 loan chưa trả của một Student (giới hạn 3).** Đây là lỗi thật: giới hạn được kiểm ở service, rồi loan được chèn ở bước sau, nên các request song song đều qua được bước kiểm |
| Cùng phép thử sau khi sửa, 3 lần | mỗi lần 3 × `201`, 7 × `409`; database có 3 loan chưa trả cho mỗi student |

Cách sửa (`LoanRepository.saveBorrow(loan, maxActiveLoans)`, `JdbcLoanRepository`): trong transaction mượn, khóa dòng member (`SELECT ... FOR UPDATE`), đếm số loan chưa trả của member, và từ chối khi chạm giới hạn.
Con số lấy từ `Member.getMaxBooks()`, và một unit test kiểm tra service có truyền đúng số đó. Bản thân race chỉ được chứng minh bằng phép thử trên MySQL thật (không có test tự động; unit test dùng repository giả nên không thể tạo race).

## Chưa làm
- Chưa thử tải với nhiều user khác nhau, chạy dài (soak test), hay kết quả lớn hơn các kích thước trên.
- Kết quả từ một máy và một lần chạy; không so sánh thống kê giữa các lần, không dùng profiler.
- Các phép thử là script chạy tay, không nằm trong `mvn test`.
- Không có connection pool, không phân trang.
- Cách sửa race chỉ áp dụng cho giới hạn mượn; các luật nhiều bước khác (ví dụ hai lần trả cùng một loan cùng lúc) chưa được thử.
