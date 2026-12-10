# Bảo mật (Task 08) — bản tiếng Việt

> Bản dịch của `docs/SECURITY.md`. Thuật ngữ kỹ thuật, tên file giữ nguyên tiếng Anh. Nếu có chỗ khác nhau, bản tiếng Anh là bản gốc.

Phạm vi: REST API (`com.library.api`), code truy cập database và cách xử lý secret. Đây là rà soát và sửa lỗi cho project nhỏ, **không** phải penetration test của bên thứ ba.

## Chạy với key
```bash
LIBRARY_API_KEY=<ít nhất 16 ký tự> mvn exec:java@api        # dùng giá trị của riêng bạn; không commit
curl -H "X-API-Key: <cùng key>" http://127.0.0.1:8080/api/books
```
Không đặt `LIBRARY_API_KEY` thì server tự tạo key ngẫu nhiên cho lần chạy đó và in một lần ra console.
Key ngắn hơn 16 ký tự thì `ApiServer` từ chối khởi động (fail secure).

## Được bảo vệ thế nào
| Rủi ro | Biện pháp | Vị trí | Evidence |
|---|---|---|---|
| Ai cũng gọi được API | Mọi request cần header `X-API-Key`, nếu không trả 401. Kiểm tra trước routing nên path lạ cũng 401 (không dò được endpoint) | `ApiServer.isAuthenticated` | `ApiSecurityTest` (7 test), demo bước 1-3 |
| Đoán key qua thời gian phản hồi | So sánh thời gian không đổi (`MessageDigest.isEqual`) | `ApiServer.isAuthenticated` | mutation 2 trong `evidence/task-08/mutation-check.txt` |
| Lộ key qua code hoặc git | Key lấy từ biến môi trường, không nằm trong source; không in ra khi lấy từ môi trường; `db.properties` nằm trong `.gitignore` | `ApiMain`, `.gitignore` | tìm key trong mọi file và log server: 0 kết quả |
| Truy cập từ máy khác | Server chỉ bind `127.0.0.1` | `ApiServer.start` | `evidence/task-07/listen-address.txt` |
| SQL injection | Chỉ dùng `PreparedStatement` với `?`; chỗ nối chuỗi duy nhất trong SQL là danh sách cột hằng; không có `createStatement` | `repository/jdbc/*` | demo bước 5-7 trên MySQL thật: `' OR '1'='1` trả `[]`, `'; DROP TABLE book; --` không làm mất bảng nào (đủ 6 bảng), chuỗi được lưu như text thường (`db-after-attacks.txt`) |
| Chèn script (XSS) | API chỉ trả JSON; Gson escape `<` và `>`; header `X-Content-Type-Options: nosniff` | `Json`, `ApiServer.send` | demo bước 8, `ApiSecurityTest.htmlInInput_...` |
| Body quá lớn | Giới hạn 16 KiB, đọc có chặn trên, trả 413 | `ApiServer.body` | demo bước 11, `bodyOverLimit_returns413` |
| Sai content type | Chỉ nhận `application/json`, nếu không trả 415 | `ApiServer.body` | demo bước 9 |
| Text quá dài chạm tới DB | Giới hạn độ dài bằng đúng kích thước cột (title 255, isbn 20, name/email 150) → 400 thay vì lỗi database | `ApiServer.maxLength` | demo bước 10, `tooLongFields_return400...` |
| Lộ thông tin trong lỗi | Lỗi nghiệp vụ trả message ngắn; lỗi database/bất ngờ chỉ trả "Internal server error", nguyên nhân nằm trong log; không có stack trace hay tên class trong body | `ApiServer.handle` | `errorBodies_neverContainStackTraces...`, `unexpectedFailure_returns500...` |
| Response bị cache | `Cache-Control: no-store` | `ApiServer.send` | demo bước 13 |
| Vượt luật nghiệp vụ khi chạy đồng thời | Giới hạn mượn được kiểm lại trong transaction mượn, sau khi khóa dòng member (phát hiện ở Task 09: một student mượn được 9 cuốn dù giới hạn 3) | `JdbcLoanRepository.saveBorrow` | `evidence/task-09/concurrency-probe-*.txt` |
| Tài khoản database quá quyền | User của ứng dụng không tạo được database khác (thấy khi tạo database thử bị từ chối) | MySQL grants | quan sát được, không phải do project thiết kế; chưa audit thêm |

Test: `src/test/java/com/library/api/ApiSecurityTest.java` (15 test, gọi HTTP thật). Mutation check: phá cố ý 4 lần (tắt auth, so khớp key theo tiền tố, bỏ giới hạn body, bỏ kiểm độ dài), mỗi lần ít nhất 1 test fail (`evidence/task-08/mutation-check.txt`).

## Chưa làm (giới hạn, nói thẳng)
- **Không có HTTPS.** Traffic là HTTP thường trên localhost. Không mở cổng ra mạng nếu chưa có proxy TLS.
- **Một key dùng chung, không có user hay role.** Ai có key làm được mọi thứ; thao tác không gắn với người; không có audit log; không xoay key.
- **Không giới hạn tần suất hay khóa khi thử sai nhiều lần.** Key dài nhưng không có gì làm chậm kẻ tấn công.
- **Key được in ra console** khi tự tạo (chỉ chấp nhận cho chạy local).
- `db.properties` lưu mật khẩu DB dạng text thường trong file local bị git bỏ qua; không dùng secret manager.
- Thư viện (`gson 2.10.1`, `mysql-connector-j 8.4.0`) **chưa** được quét lỗ hổng đã biết.
- Ký tự đại diện `LIKE` (`%`, `_`) trong chuỗi tìm kiếm không bị escape. Không phải injection, nhưng người dùng khớp được nhiều dòng hơn đã gõ.
- Console menu không có đăng nhập (chương trình chạy local bởi một người).
- Chưa ai khác review; chưa chạy công cụ quét bảo mật tự động nào.
