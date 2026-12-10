# Chiến lược test — bản tiếng Việt

> Bản dịch của `docs/TEST_STRATEGY.md`. Thuật ngữ kỹ thuật, tên file giữ nguyên tiếng Anh. Nếu có chỗ khác nhau, bản tiếng Anh là bản gốc.

Một trang nói rõ: test cái gì, ở tầng nào, bằng cách nào, và cái gì **chưa** test. Chi tiết nằm trong `TESTING.md`, `SECURITY.md`, `PERFORMANCE.md`.
Số liệu: 115 test tự động (104 + 11 test tích hợp JDBC), đều pass; coverage 70,9% số dòng (JaCoCo, `evidence/coverage/`).

## 1. Mục tiêu
1. Luật nghiệp vụ không hỏng khi sửa code (giới hạn mượn, hạn trả, tiền phạt).
2. API xử lý đúng với đầu vào tốt và xấu, không lộ và không nhận thứ không nên nhận.
3. Vấn đề chỉ lộ với MySQL thật, đồng thời thật hoặc dữ liệu lớn vẫn được tìm ra, kể cả khi phải kiểm bằng tay.
4. Nói rõ phần chưa phủ, để không ai tin vào một test không tồn tại.

## 2. Các tầng
| Tầng | Kiểm tra gì | Cách làm | Số test | Chạy trong `mvn test` |
|---|---|---|---|---|
| Unit: domain | Luật của `Member`/`Student`/`Teacher`, validation `Book`/`Loan`, số ngày quá hạn | JUnit 5, không I/O; test LSP tham số hóa trên mọi lớp con `Member` | 25 | có |
| Unit: strategy và factory | Phạt theo loại member, tạo đúng lớp, loại lạ bị từ chối | JUnit 5 | 14 | có |
| Service | Mượn, trả, phạt, giới hạn, trùng lặp, không tìm thấy | Service thật với **repository giả trong bộ nhớ** và `Clock` cố định (2026-12-08) | 31 | có |
| API (component) | Endpoint, mã trạng thái, JSON, lỗi | `HttpServer` thật trên cổng trống, gọi HTTP thật; phía sau là repository giả | 19 | có |
| Security | Key, giới hạn kích thước/kiểu/độ dài, text độc hại, header, body lỗi | Cùng cách dựng HTTP | 15 | có |
| Tích hợp database | SQL, ràng buộc, transaction, đồng thời thật | `JdbcRepositoryIntegrationTest`: MySQL thật, database riêng `library_test` (tên phải kết thúc bằng `_test`), schema tạo lại từ `schema.sql`. Bị bỏ qua (không báo lỗi) khi thiếu `library_test` | 11 | có (cần `library_test`) |
| Performance | Kế hoạch truy vấn và thời gian, thông lượng API | `PerfSql.java`, `ApiLoad.java`, 500k loan | – | **không** |
| Đồng thời | Cuốn cuối cùng, giới hạn của member | Phép thử `ApiLoad.java` trên MySQL thật | – | **không** |
| Cấu trúc tĩnh | Luật tầng (service/app không import JDBC, SQL chỉ ở `repository.jdbc`) | Kiểm bằng `grep`, lưu ở `evidence/*/dependency-check.txt` | – | **không** |

Hai tầng thiếu test tự động có cùng một lý do: cần database thật. Unit test và API test cố ý tránh MySQL (nhanh, lặp lại được, chạy ở đâu cũng được) và làm được vậy vì service phụ thuộc interface.

## 3. Vì sao chọn các kỹ thuật này
- **Repository giả thay vì Mockito:** bản giả hoạt động như một database nhỏ (mượn thì tồn kho giảm), nên test kiểm tra kết quả, không kiểm tra method nào được gọi.
- **`Clock` cố định:** hạn trả và tiền phạt là ngày tháng; đồng hồ thật làm test đổi kết quả theo từng ngày.
- **HTTP thật cho test API:** bắt được lỗi routing, header, JSON mà gọi method trực tiếp sẽ bỏ sót.
- **Test LSP tham số hóa:** thêm một lớp con `Member` mới vào một danh sách là tự động được kiểm với cùng hợp đồng.
- **Mutation check làm tay:** cố ý phá code và xác nhận test fail. Đã làm 3 lần ở Task 06, 2 lần ở Task 07, 4 lần ở Task 08. Chưa dùng công cụ mutation (như PIT).
- **Coverage là bản đồ, không phải mục tiêu:** JaCoCo cho thấy phần nào không test nào chạy tới. Không đặt mức tối thiểu và con số không được chỉnh.

## 4. Bản đồ rủi ro → test
| Rủi ro | Được phủ bởi | Độ mạnh |
|---|---|---|
| Sai giới hạn mượn hoặc hạn trả theo loại member | `MemberTest`, `BorrowServiceTest`, mutation check | mạnh |
| Sai số tiền phạt | `FineStrategyTest`, `BorrowServiceTest` (Student 14000, Teacher 7000) | mạnh |
| Trả hai lần, id không tồn tại, hết bản | `BorrowServiceTest`, `ApiServerTest` | mạnh |
| Loại `Member` mới phá hợp đồng | test LSP tham số hóa | mạnh |
| Truy cập không xác thực, đầu vào xấu, lộ lỗi | `ApiSecurityTest`, mutation check, demo trên MySQL | mạnh, chỉ ở tầng API |
| SQL injection | Rà soát code (chỉ `PreparedStatement`), demo trên MySQL thật; repository nay cũng chạy với MySQL thật trong test | vừa: demo, chưa có test tự động riêng cho injection |
| Hai người mượn cuốn cuối cùng | `JdbcRepositoryIntegrationTest` (20 luồng, đúng 1 người thắng) cùng phép thử Task 09 | khá: tự động, một máy |
| Cùng một member mượn song song vượt giới hạn | Từng là lỗi thật (9 loan, giới hạn 3), đã sửa. Nay có test tự động (10 luồng, đúng 3 thành công); bỏ khóa `FOR UPDATE` thì test fail (10 loan) | khá: tự động, chứng minh bằng mutation |
| Truy vấn quá hạn chậm | `EXPLAIN` và đo thời gian trên 500k dòng (80 ms; 4,3 ms sau khi index ghép vào `schema.sql`) | vừa: chạy tay |
| Transaction rollback khi lỗi | Test tích hợp kiểm tra mượn bị từ chối thì không để lại dòng loan và không đổi tồn kho. Lời gọi `rollback()` tường minh **chưa** được chứng minh (mutation sống sót: đóng kết nối cũng hủy thay đổi) | vừa-yếu |
| Hành vi menu console | Chỉ demo | **yếu** |
| Ràng buộc schema | `negative-tests` chạy tay ở Task 02; các ca CHECK và FK cũng có trong `JdbcRepositoryIntegrationTest` | vừa-mạnh |

## 5. Coverage thực tế
Số dòng, toàn project **70,9%** (trước khi có test tích hợp là 47,7%): `service.impl`, `factory`, `strategy`, `exception` 100%, `api` 97%, `domain` 94%, **`repository.jdbc` 84,7%** (trước đó 0%). **Vẫn 0%:** `app` (console), `Main`, `ApiMain`, `DatabaseConnection`. Thứ gì cần console hoặc phần nối ứng dụng thật thì chưa có test tự động.

## 6. Những gì chưa test (nói thẳng)
- Lời gọi `rollback()` tường minh chưa được test nào chứng minh (mutant tương đương); chưa có test ngắt kết nối giữa transaction.
- Test tích hợp cần MySQL local và database `library_test`; ở máy không có thì bị bỏ qua chứ không báo lỗi.
- Không có test performance hay đồng thời tự động; các phép thử là script chạy tay trên một máy, mỗi cái một lần.
- Không test `Main`, `ApiMain`, `ConsoleMenu`, `ConsoleIO`.
- Không kiểm tự động luật tầng (đã kiểm bằng `grep` và có thể vỡ mà không ai biết).
- Chưa quét lỗ hổng thư viện, chưa có review bảo mật độc lập, chưa có HTTPS.
- Không có dữ liệu test ngoài seed và 500k dòng sinh ra; không có test chạy dài (soak test).

## 7. Bước tiếp theo, theo thứ tự giá trị
1. ~~Test tích hợp JDBC~~ đã xong và pass (11 test). `library_test` được quản trị viên tạo một lần bằng `database/create_test_db.sql`.
2. **Luật tầng thành test** (ví dụ ArchUnit) thay cho `grep` thủ công.
3. ~~Áp dụng index ghép~~ đã xong: `idx_loan_open_due (return_date, due_date)` nằm trong `schema.sql` (80 ms xuống 4,3 ms). Giữ `PerfSql.java` làm kiểm tra hồi quy.
4. Phân trang cho các endpoint danh sách, rồi chạy lại test tải.
5. Có thể dùng công cụ mutation (PIT) thay cho mutation check làm tay.

## 8. Cách chạy
```bash
mvn test                       # 115 test (11 cái cần library_test) + báo cáo coverage ở target/site/jacoco/index.html
LIBRARY_API_KEY=<16+ ký tự> mvn exec:java@api -Dexec.args=8089     # rồi chạy các script trong evidence/task-07..09
```
