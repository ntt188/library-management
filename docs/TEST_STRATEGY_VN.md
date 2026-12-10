# Chiến lược test — bản tiếng Việt

> Bản dịch của `docs/TEST_STRATEGY.md`. Thuật ngữ kỹ thuật, tên file giữ nguyên tiếng Anh. Nếu có chỗ khác nhau, bản tiếng Anh là bản gốc.

Một trang nói rõ: test cái gì, ở tầng nào, bằng cách nào, và cái gì **chưa** test. Chi tiết nằm trong `TESTING.md`, `SECURITY.md`, `PERFORMANCE.md`.
Số liệu: 104 test tự động, đều pass; coverage 47,7% số dòng (JaCoCo, `evidence/coverage/`).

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
| Tích hợp database | SQL, ràng buộc, transaction | Demo và `negative-tests` chạy tay trên MySQL (Task 02, 03, 07, 08) | – | **không** |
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
| SQL injection | Rà soát code (chỉ `PreparedStatement`), demo trên MySQL thật | vừa: chỉ demo, không có test tự động |
| Hai người mượn cuốn cuối cùng | Phép thử trên MySQL thật (30 yêu cầu, 1 thành công) | vừa: chạy tay |
| Cùng một member mượn song song vượt giới hạn | Phép thử trên MySQL thật; từng là lỗi thật (9 loan, giới hạn 3), đã sửa | vừa: chạy tay, không có test tự động |
| Truy vấn quá hạn chậm | `EXPLAIN` và đo thời gian trên 500k dòng (80 ms; 3,8 ms với index tốt hơn, chưa áp dụng) | vừa: chạy tay |
| Transaction thật sự rollback khi lỗi | Chỉ thấy trong demo | **yếu** |
| Hành vi menu console | Chỉ demo | **yếu** |
| Ràng buộc schema | `negative-tests` chạy tay ở Task 02 | vừa: chạy tay |

## 5. Coverage thực tế
Số dòng: `service.impl`, `factory`, `strategy` 100%, `api` 97%, `domain` 94%. **0%:** `repository.jdbc`, `app` (console), `Main`, `ApiMain`, `DatabaseConnection`. Khớp với bảng trên: thứ gì cần MySQL hoặc console thì không có test tự động.

## 6. Những gì chưa test (nói thẳng)
- Repository JDBC, nội dung SQL, rollback transaction và bản sửa race không có test tự động.
- Không có test performance hay đồng thời tự động; các phép thử là script chạy tay trên một máy, mỗi cái một lần.
- Không test `Main`, `ApiMain`, `ConsoleMenu`, `ConsoleIO`.
- Không kiểm tự động luật tầng (đã kiểm bằng `grep` và có thể vỡ mà không ai biết).
- Chưa quét lỗ hổng thư viện, chưa có review bảo mật độc lập, chưa có HTTPS.
- Không có dữ liệu test ngoài seed và 500k dòng sinh ra; không có test chạy dài (soak test).

## 7. Bước tiếp theo, theo thứ tự giá trị
1. **Test tích hợp JDBC trên database test riêng** (cần một database mà user của ứng dụng được phép tạo hoặc reset). Việc này cũng biến bản sửa race thành test tự động và phủ các vùng 0% như transaction. Hiện bị chặn vì `library_user` không tạo được database.
2. **Luật tầng thành test** (ví dụ ArchUnit) thay cho `grep` thủ công.
3. **Áp dụng index ghép** `(return_date, due_date)` vào `schema.sql`, rồi giữ script đo thời gian làm kiểm tra hồi quy.
4. Phân trang cho các endpoint danh sách, rồi chạy lại test tải.
5. Có thể dùng công cụ mutation (PIT) thay cho mutation check làm tay.

## 8. Cách chạy
```bash
mvn test                       # 104 test + báo cáo coverage ở target/site/jacoco/index.html
LIBRARY_API_KEY=<16+ ký tự> mvn exec:java@api -Dexec.args=8089     # rồi chạy các script trong evidence/task-07..09
```
