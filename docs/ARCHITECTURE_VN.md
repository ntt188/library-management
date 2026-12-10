# Architecture – Library Management System (bản tiếng Việt)

> Bản dịch của [ARCHITECTURE.md](ARCHITECTURE.md). Thuật ngữ kỹ thuật, tên file, tên class, đường dẫn giữ nguyên tiếng Anh. Nếu hai bản khác nhau thì bản tiếng Anh là bản gốc.

## 1. Layered Architecture

```
┌──────────────────────────────┐
│  app        (Console UI)     │  đọc input, in output
└──────────────┬───────────────┘
               │ gọi
┌──────────────▼───────────────┐
│  service    (Business rules) │  BookService, MemberService, BorrowService
└───────┬──────────────┬───────┘
        │ dùng         │ dùng
┌───────▼──────┐  ┌────▼─────────────────────┐
│  domain      │  │ repository (interfaces)  │
│  Book,       │◄─┤ BookRepository, ...      │
│  Member,Loan │  └────▲─────────────────────┘
└──────────────┘       │ implements
                ┌──────┴───────────────┐
                │ repository.jdbc      │  SQL + JDBC → MySQL
                └──────────────────────┘

Các package hỗ trợ: strategy, factory (Task 05), exception (Task 03), util (DB connection)
```

## 2. Trách nhiệm của từng package

| Package | Trách nhiệm | Được phép phụ thuộc vào |
|---|---|---|
| `Main` (root package) | Composition root: tạo và nối (wire) tất cả object | mọi package |
| `app` | Console menu, input/output | `service` (interfaces), `domain`, `exception` |
| `service` | Service interfaces; `service.impl` chứa phần cài đặt với business rules | `domain`, `repository` (interfaces), `exception`, `factory` |
| `domain` | Entities | không package nào của project |
| `repository` | Interfaces truy cập dữ liệu | `domain` |
| `repository.jdbc` | Cài đặt JDBC/SQL | `repository`, `domain`, `util`, `factory` |
| `strategy` | Luật tính phạt (Strategy pattern) | không package nào của project |
| `factory` | Tạo `Member` và tìm `FineStrategy` theo loại | `domain`, `strategy`, `exception` |
| `exception` | Custom business exceptions | không package nào |
| `util` | DB connection, đọc config | không package nào |

## 3. Dependency rules (kiểm tra ở Task 01)
1. `domain` không import package nào khác của project.
2. `service` và `app` không bao giờ import `repository.jdbc` (không có SQL ngoài package JDBC). Chỉ `Main` (composition root) biết các class JDBC.
3. `app` không chứa business rules; `service` không chứa SQL hay `System.out`.
4. Phụ thuộc đi một chiều: `app → service → repository (interface) ← repository.jdbc`.

Quy tắc 2 và thiết kế dựa trên interface giúp đổi database hoặc dùng repository giả (fake) khi test mà không phải sửa `service`.

## 4. Luồng chính: mượn sách
1. `app` đọc `memberId`, `bookId` và gọi `BorrowService.borrowBook`.
2. `service` load Member và Book qua repository interfaces, kiểm tra luật (còn bản, giới hạn mượn), tạo `Loan`, giảm số bản còn lại, lưu cả hai.
3. `repository.jdbc` chạy SQL.
4. `app` in kết quả hoặc thông báo lỗi.

*(Bước 2–3 được cài đặt ở Task 03; Task 01 chỉ định nghĩa cấu trúc và hợp đồng.)*

## 5. Các quyết định thiết kế
- **JDBC không dùng framework:** đơn giản cho người mới và thể hiện trực tiếp kỹ năng SQL/database.
- **Repository interfaces:** giữ service layer độc lập với MySQL; đồng thời làm cho unit testing (Task 06) khả thi.
- **Không có DTO/Controller/Spring layers:** không cần thiết cho một console MVP.
- **Domain classes ban đầu chỉ là khung:** `Book`, `Member`, `Loan` lúc đầu chỉ chứa dữ liệu; hành vi phong phú hơn (inheritance, rules) đến ở Task 03.

## 6. Thay đổi ở Task 03 (sau Task 01)
- `Main` chuyển từ `app` sang root package `com.library` để quy tắc 2 vẫn đúng với `app`.
- Service implementations đặt trong `service.impl`; interfaces vẫn ở `service`.
- `BookService.addBook` giờ nhận `categoryId`; `MemberService.registerMember` nhận member `type`.
- `LoanRepository` thay `save/update` bằng `saveBorrow` và `saveReturn`: mỗi hàm insert/update loan **và** đổi `book.available_copies` trong một database transaction, nên tồn kho và loan không thể lệch nhau.
- `Clock` được inject vào service để kiểm soát ngày khi test (Task 06).

## 7. Thay đổi ở Task 05
- Package mới `strategy` (`FineStrategy` + luật theo loại member) và `factory` (`MemberFactory`, `FineStrategyFactory`). Xem `docs/DESIGN_PATTERNS.md`.
- `BorrowServiceImpl` và `MemberServiceImpl` nhận các factory qua constructor; `JdbcMemberRepository` nhận `MemberFactory`. `Main` đăng ký (register) các loại.
- Hai khối `switch (type)` và hằng số `FINE_PER_DAY` đã bị xóa.

## 8. DTO (thêm cùng REST API)
DTO (Data Transfer Object) là các đối tượng mang đúng dữ liệu JSON đi vào và đi ra hệ thống. Chúng nằm trong `com.library.api.dto`: ba DTO request (`AddBookRequestDto`, `RegisterMemberRequestDto`, `BorrowRequestDto`), ba DTO response (`BookResponseDto`, `MemberResponseDto`, `LoanResponseDto`) và `ErrorResponseDto`.

**Vì sao chỉ ở ranh giới API, không dùng giữa service và app:**
- Chỉ phía bên ngoài (client JSON) cần hình dạng dữ liệu ổn định và không được lộ chi tiết bên trong domain, nên DTO dùng ở đó. DTO response có thể thêm hoặc ẩn một trường mà không phải đổi `Book`, `Member`, `Loan`.
- Bên trong ứng dụng, service trả đối tượng domain. `Book`, `Member`, `Loan` là bất biến và không chứa gì cần giấu, nên thêm DTO giữa service và console sẽ thêm khoảng bảy lớp cùng code ánh xạ mà không giải quyết vấn đề cụ thể nào ở quy mô này.

**Đánh đổi:** console (`app`) và API đều biết các lớp domain. Nếu domain đổi, cả hai phải kiểm tra; chỉ API được DTO bảo vệ. Với project lớn hơn, DTO theo từng tầng (hoặc từng use case) đáng để đổi lấy thêm code.
