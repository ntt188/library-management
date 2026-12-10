# Design Patterns (Task 05) – bản tiếng Việt

> Bản dịch của [DESIGN_PATTERNS.md](DESIGN_PATTERNS.md). Thuật ngữ kỹ thuật, tên file, tên class, đường dẫn giữ nguyên. Nếu hai bản khác nhau thì bản tiếng Anh là bản gốc.

Đường dẫn tính từ `src/main/java/com/library/`. Evidence: `evidence/task-05/`.

| Pattern | Vấn đề ở code Task 04 | Giải pháp | Vị trí |
|---|---|---|---|
| **Strategy** | Tiền phạt là một hằng số cố định (`FINE_PER_DAY = 1000`) trong `BorrowServiceImpl`; mọi member phạt như nhau và muốn thêm luật mới phải sửa service. | Interface `FineStrategy` (`calculate(daysOverdue)`); mỗi luật một class: `StudentFineStrategy` (1000 VND/ngày), `TeacherFineStrategy` (500 VND/ngày), cả hai dùng lại `PerDayFineStrategy`. | `strategy/`; được dùng trong `service/impl/BorrowServiceImpl.java` hàm `returnBook` |
| **Factory** (kiểu registry) | Hai bản `switch (type)` tạo `Student`/`Teacher`: ở `MemberServiceImpl` và `JdbcMemberRepository`. | `MemberFactory.create(...)` tạo Member từ tên loại; `FineStrategyFactory.forMemberType(...)` trả về strategy. Các loại được thêm bằng `register(...)`, không còn `switch`. | `factory/`; nối (wire) trong `Main.java` |

## Business rule được thay đổi có chủ đích
Phạt Teacher giờ là **500 VND/ngày** (student vẫn 1000). Trước Task 05 mọi member đều bị phạt 1000. Đây là yêu cầu "phạt theo loại member"; mức 500 là lựa chọn của tôi và có thể đổi trong `TeacherFineStrategy`. Hành vi của student không đổi.

## Không dùng: Builder
`Book`, `Member`, `Loan` chỉ có 4–6 field và một constructor tự nhiên, nên Builder chỉ thêm code mà không giải quyết vấn đề nào. Bỏ qua có chủ đích.

## Kết quả Open/Closed
Thêm một member type + luật phạt = viết một subclass `Member` mới, một `FineStrategy` mới, và thêm hai dòng `register(...)` trong `Main` (composition root). Không phải sửa `switch`, service hay repository nào. Chứng minh: `evidence/task-05/ocp-proof/OcpProof.java` thêm loại `VISITOR` mà không đổi class có sẵn nào.

## Giới hạn (nói thẳng)
- Muốn lưu một member type mới vào DB thì còn phải thêm vào `ENUM member_type` (`database/schema.sql`); phần chứng minh chỉ chạy trong bộ nhớ.
- Registry trong `Main` vẫn là chỗ phải sửa khi thêm loại (không tránh được với bất kỳ composition root nào).
- Mức phạt Teacher 500 VND/ngày được kiểm bằng `OcpProof` (14 ngày → 7000.00), không phải bằng demo end-to-end với loan quá hạn của teacher. Test tự động đến ở Task 06.
