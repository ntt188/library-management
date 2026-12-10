# REST API (Task 07) — bản tiếng Việt

> Bản dịch của `docs/API.md`. Thuật ngữ kỹ thuật, tên file, đường dẫn giữ nguyên tiếng Anh. Nếu có chỗ khác nhau, bản tiếng Anh là bản gốc.

Một "cửa vào" thứ hai cho cùng các service. Console app (`Main`) không đổi; `ApiMain` khởi động HTTP server thay cho menu.

## Chạy
```bash
mvn exec:java@api                      # không cần cấu hình: key ngẫu nhiên được in ra khi khởi động
# hoặc key cố định để demo (ít nhất 16 ký tự, giá trị của riêng bạn; xem docs/SECURITY_VN.md):
LIBRARY_API_KEY=demo-local-key-1234 mvn exec:java@api   # http://127.0.0.1:8080/api
mvn exec:java@api -Dexec.args=8089     # cổng khác
./evidence/task-07/api-demo.sh         # chạy demo (cần cổng 8089 và cùng key trong biến môi trường)
```
Mọi request phải gửi `X-API-Key: <key>`; body của `POST` phải là `Content-Type: application/json`.
Server chỉ nghe ở **127.0.0.1**. Chi tiết bảo mật: `docs/SECURITY_VN.md`. Tốc độ và đồng thời: `docs/PERFORMANCE_VN.md`.

## Endpoints
| Method và path | Body | Thành công | Lỗi |
|---|---|---|---|
| `GET /api/books` hoặc `?title=kw` | – | 200 danh sách | – |
| `POST /api/books` | `{title, isbn, categoryId, copies}` | 201 sách | 400 title/ISBN rỗng, trùng ISBN, số bản sai |
| `GET /api/members` | – | 200 danh sách | – |
| `POST /api/members` | `{name, email, type}` (`STUDENT`/`TEACHER`, không phân biệt hoa thường) | 201 member | 400 type sai, name rỗng, email sai hoặc trùng |
| `POST /api/loans` | `{memberId, bookId}` | 201 loan (hạn trả theo loại member) | 404 không có member/sách; 409 hết bản, member chạm giới hạn |
| `POST /api/loans/{id}/return` | – | 200 loan có `returnDate` và `fineAmount` | 404 không có loan; 409 đã trả rồi |
| `GET /api/loans/overdue` | – | 200 danh sách | – |

Thiếu key: 401 (với mọi path). Path khác: 404; path đúng nhưng sai method: 405; JSON hỏng hoặc thiếu trường: 400;
body quá 16 KiB: 413; sai content type: 415. Mọi response (kể cả lỗi) là JSON; lỗi có dạng `{"error": "..."}`. Ngày theo ISO (`2026-12-08`).

## Ánh xạ mã trạng thái (`ApiServer.statusOf`)
| Exception | HTTP | Ý nghĩa |
|---|---|---|
| `InvalidInputException` | 400 | request sai |
| `BookNotFound`, `MemberNotFound`, `LoanNotFound` | 404 | đối tượng không tồn tại |
| `BookNotAvailable`, `BorrowLimitExceeded`, `LoanAlreadyReturned` | 409 | request hợp lệ nhưng luật nghiệp vụ từ chối |
| `DataAccessException`, lỗi bất ngờ | 500 | client chỉ nhận "Internal server error"; nguyên nhân nằm trong log của server |

## Thiết kế
- `com.library.api.ApiServer` chỉ dùng **interface service**, domain và exception. Không import `repository.jdbc`, `java.sql` hay `util`. Luật nghiệp vụ không viết lại: API gọi `BorrowService.borrowBook`.
- Dùng `HttpServer` của JDK với 16 worker thread; thư viện thêm mới duy nhất là **Gson 2.10.1** (JSON). Không dùng Spring để khớp phạm vi "Java thuần + JDBC".
- DTO nằm trong `com.library.api.dto` (`AddBookRequestDto`, `RegisterMemberRequestDto`, `BorrowRequestDto`, `BookResponseDto`, `MemberResponseDto`, `LoanResponseDto`, `ErrorResponseDto`): mỗi dạng JSON một record, nên JSON không đổi khi domain đổi. Xem `docs/ARCHITECTURE_VN.md`, mục 8.
- `ApiMain` là composition root thứ hai; phần wiring cố ý giống `Main`.

## Test
`ApiServerTest` (19) và `ApiSecurityTest` (15) gọi **HTTP thật** vào server trên cổng trống, với repository giả (không cần MySQL). Tổng số test của project hiện là 104.
Kết quả và evidence: `evidence/task-07/`, `evidence/task-08/`.

## Giới hạn đã biết
- Một API key dùng chung, không có user hay role, không HTTPS (chỉ localhost); xem `docs/SECURITY_VN.md`.
- Không phân trang (`GET /api/books` và `/api/loans/overdue` trả mọi dòng), không có `PUT`/`DELETE`.
- Test tải và đồng thời chạy bằng script chạy tay trên một máy (`docs/PERFORMANCE_VN.md`), không nằm trong `mvn test`.
- Không có test cho `ApiMain`; chạy API với MySQL thật chỉ kiểm bằng tay (`evidence/task-07/api-demo-output.txt`).
- Dưới `mvn exec:java`, driver được nạp tường minh trong `ApiMain` (tra cứu tự động báo "No suitable driver" trong handler thread).
