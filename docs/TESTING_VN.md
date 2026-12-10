# Testing (Task 06) – bản tiếng Việt

> Bản dịch của [TESTING.md](TESTING.md). Thuật ngữ kỹ thuật, tên file, tên class, đường dẫn giữ nguyên. Nếu hai bản khác nhau thì bản tiếng Anh là bản gốc.

Chạy: `mvn test` (JUnit 5, không cần database). Kết quả lần chạy được ghi lại: **69 tests, 0 failures** (`evidence/task-06/mvn-test-output.txt`).

## Cách tiếp cận
- **Unit tests, không dùng MySQL:** service phụ thuộc repository interfaces, nên test dùng bản giả trong bộ nhớ (in-memory fakes) tại `src/test/java/com/library/support/FakeRepositories.java`. Không dùng Mockito cho đơn giản.
- **`Clock` cố định:** `Clock.fixed(2026-12-08)` được inject vào service, nên hạn trả và tiền phạt lặp lại được.
- **Test đúng và test sai:** mỗi luật có một test "chạy đúng" và một test "bị từ chối" (input rỗng, trùng, vượt giới hạn, hết bản, đã trả rồi, id không tồn tại).
- **Đặt tên:** `method_condition_expectedResult`.

## Phạm vi được test
| Test class | Số test | Kiểm tra |
|---|---|---|
| `domain/MemberTest` | 11 | **LSP**: với mọi subclass của `Member`, giới hạn > 0, đạt giới hạn đúng ở mức max, hạn trả = ngày mượn + loan days; thêm student 3/14, teacher 5/30, biên tháng/năm |
| `domain/BookTest` | 6 | validation, trim, còn sách hay không |
| `domain/LoanTest` | 8 | quá hạn đúng/sau hạn, số ngày quá hạn, loan đã trả, trả hai lần, hạn < ngày mượn |
| `strategy/FineStrategyTest` | 9 | student 1000/ngày, teacher 500/ngày, 0 và số ngày âm, rate âm bị từ chối, luật tùy chỉnh |
| `factory/FactoryTest` | 5 | đúng subclass, không phân biệt hoa thường, type lạ/null, strategy theo type |
| `service/BorrowServiceTest` | 13 | luật mượn (hạn trả, tồn kho, giới hạn 3/5, hết bản, id lạ), trả (đúng hạn, student 14000, teacher 7000, hai lần, không tồn tại), danh sách quá hạn |
| `service/MemberServiceTest` | 10 | đăng ký student/teacher, tên rỗng, email sai, email trùng, type lạ |
| `service/BookServiceTest` | 7 | thêm sách, field rỗng, 0 bản, ISBN trùng, tìm kiếm |

## Test có ý nghĩa không? (mutation check)
Tôi cố ý phá code chính ba lần (`evidence/task-06/mutation-check.txt`): lệch một đơn vị ở giới hạn mượn (4 test fail), đổi phạt teacher 500→1000 (4 fail), hạn trả bỏ qua loan days (5 fail). Sau khi khôi phục code, cả 69 test pass lại.

## Giới hạn (nói thẳng)
- **Chưa test:** JDBC repositories và SQL (cần database thật), console menu (`ConsoleMenu`/`ConsoleIO`), `Main`. Các phần này được kiểm bằng demo ở Task 03–05, không phải bằng test tự động.
- **Fake không phải database:** transaction thật (commit/rollback, guard `available_copies > 0`) và concurrency **chưa** được test.
- **Coverage:** đã đo bằng JaCoCo từ sau Task 09 (xem mục "Coverage" bên dưới). Đây chỉ là phép đo; không đặt mức tối thiểu và con số không được chỉnh cho đẹp.
- Mutation check làm thủ công (3 lần), không dùng công cụ tự động như PIT.


## Bổ sung sau này (Task 07-09)
Sau khi viết tài liệu này, project có thêm `ApiServerTest` (19 test), `ApiSecurityTest` (15) và một test mới trong `BorrowServiceTest`, nên `mvn test` hiện chạy **104 test**. Các phép thử hiệu năng và đồng thời là script chạy tay, không nằm trong `mvn test` (xem `docs/PERFORMANCE_VN.md`). Giới hạn "không có test đồng thời" ở trên vẫn đúng với test tự động.

## Coverage (JaCoCo 0.8.12, thêm sau Task 09)
`mvn test` giờ còn tạo `target/site/jacoco/index.html`. Kết quả với cả 104 test (`evidence/coverage/`): **47,7% số dòng (316/663), 48,7% instruction, 64,3% branch.**
| Package | Số dòng |
|---|---|
| `service.impl`, `factory`, `strategy` | 100% |
| `api` | 97,1% (134/138) |
| `domain` | 93,8% (75/80) |
| `exception` | 80,0% |
| `com.library` (`Main`, `ApiMain`), `app` (`ConsoleMenu`, `ConsoleIO`), `repository.jdbc`, `util` | **0%** |

Tổng thấp là thật, không phải lỗi đo: logic nghiệp vụ và API được phủ tốt, còn mọi thứ cần MySQL hoặc console (repository JDBC 177 dòng, menu console 93, các class `Main` 49, `DatabaseConnection` 15) **không có test tự động**. Các phần này chỉ được kiểm bằng demo và phép thử chạy tay. Coverage chỉ cho biết dòng đó đã chạy, không cho biết được kiểm tra tốt; mutation check là bằng chứng tốt hơn cho phần đã test.

### Cập nhật (test tích hợp JDBC)
`JdbcRepositoryIntegrationTest` (11 test, database `library_test`) nay phủ JDBC, ràng buộc SQL, hành vi transaction và đồng thời thật. `mvn test` chạy **115 test**, coverage **70,9%** số dòng (`repository.jdbc` 84,7%). Vì vậy các câu ở trên nói JDBC chưa được test đã cũ; xem `docs/TEST_STRATEGY_VN.md`.
