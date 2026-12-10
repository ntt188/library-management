# Database Design – library_db (MySQL 8, InnoDB) – bản tiếng Việt

> Bản dịch của [DATABASE_DESIGN.md](DATABASE_DESIGN.md). Thuật ngữ kỹ thuật, tên bảng, tên cột, tên file giữ nguyên. Nếu hai bản khác nhau thì bản tiếng Anh là bản gốc.

Scripts: [`database/schema.sql`](../database/schema.sql), [`seed.sql`](../database/seed.sql), [`verify.sql`](../database/verify.sql), [`negative-tests.sql`](../database/negative-tests.sql)

## 1. ERD

```mermaid
erDiagram
    CATEGORY ||--o{ BOOK : "classifies"
    BOOK ||--o{ BOOK_AUTHOR : "has"
    AUTHOR ||--o{ BOOK_AUTHOR : "writes"
    BOOK ||--o{ LOAN : "is borrowed in"
    MEMBER ||--o{ LOAN : "makes"

    CATEGORY { int id PK
               varchar name UK }
    AUTHOR { int id PK
             varchar name }
    BOOK { int id PK
           varchar isbn UK
           varchar title
           smallint publish_year
           int category_id FK
           int total_copies
           int available_copies }
    BOOK_AUTHOR { int book_id PK,FK
                  int author_id PK,FK }
    MEMBER { int id PK
             varchar name
             varchar email UK
             enum member_type
             date joined_date }
    LOAN { int id PK
           int book_id FK
           int member_id FK
           date borrow_date
           date due_date
           date return_date
           decimal fine_amount }
```

## 2. Các bảng

| Bảng | Mục đích | Ràng buộc chính |
|---|---|---|
| `category` | Thể loại sách | PK `id`, UNIQUE `name` |
| `author` | Tác giả | PK `id` |
| `book` | Sách và tồn kho | PK `id`, UNIQUE `isbn`, FK `category_id`, CHECK `0 ≤ available_copies ≤ total_copies` |
| `book_author` | Bảng nối sách ↔ tác giả (N–N) | Composite PK `(book_id, author_id)`, 2 FK với `ON DELETE CASCADE` |
| `member` | Thành viên thư viện | PK `id`, UNIQUE `email`, ENUM `member_type` (STUDENT/TEACHER) |
| `loan` | Phiếu mượn | PK `id`, FK `book_id`, FK `member_id`, CHECK `due_date ≥ borrow_date`, CHECK `fine_amount ≥ 0` |

## 3. Quan hệ
- Category 1–N Book: mỗi sách thuộc đúng một thể loại.
- Book N–N Author: giải quyết bằng `book_author`.
- Member 1–N Loan và Book 1–N Loan: `loan` ghi lại ai mượn sách nào và khi nào. `return_date IS NULL` nghĩa là còn đang mượn.

## 4. Các quyết định thiết kế
- **Kiểu dữ liệu:** `DECIMAL(10,2)` cho tiền (không bao giờ dùng FLOAT), `DATE` cho ngày, `ENUM` cho tập loại member cố định (được Strategy pattern dùng ở Task 05), `utf8mb4` cho tiếng Việt.
- **Ràng buộc đặt ở database, không chỉ ở Java:** UNIQUE, CHECK, FK và NOT NULL bảo vệ dữ liệu kể cả khi code ứng dụng có bug.
- **Không cascade trên `loan`:** member và sách đã có lịch sử mượn không thể bị xóa, nên lịch sử được giữ lại.
- **Indexes:** trên `loan(member_id)`, `loan(book_id)` và index ghép `loan(return_date, due_date)` cho các truy vấn "loan của một member", "loan của một sách" và "quá hạn". Cột PK và UNIQUE tự có index.
  - **Thay đổi sau Task 09:** index gốc `loan(due_date)` không được truy vấn quá hạn (`return_date IS NULL AND due_date < ?`) sử dụng (đo trên 500.004 loan: quét toàn bảng, 80 ms) vì gần như mọi loan có `due_date` trong quá khứ. Đã thay bằng `idx_loan_open_due (return_date, due_date)`: 4,3 ms trên cùng dữ liệu (`docs/PERFORMANCE_VN.md`, `evidence/task-09/sql-timing-after-index-fix.txt`). Ảnh ERD của Task 02 vẫn hiển thị index cũ.
- **`available_copies` được lưu sẵn (denormalized)** thay vì tính từ `loan` mỗi lần. Đây là sự đánh đổi có chủ đích để đọc đơn giản và nhanh; service layer phải cập nhật nó cùng với loan (Task 03).
- **`fine_amount` được lưu trên `loan`** khi trả sách, nên khi luật phạt đổi sau này thì dữ liệu lịch sử không bị thay đổi.

## 5. Normalization
- **1NF:** mọi cột chứa một giá trị; danh sách nhiều tác giả là một bảng riêng, không phải một cột ngăn cách bằng dấu phẩy.
- **2NF:** trong `book_author` không có cột non-key; mọi bảng khác có PK một cột.
- **3NF:** tên category chỉ nằm ở `category`, dữ liệu member chỉ nằm ở `member`; cột non-key không phụ thuộc vào cột non-key khác.
- Ngoại lệ có chủ đích duy nhất là `book.available_copies` (xem ở trên).
