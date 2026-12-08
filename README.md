# Library Management System

Console application quản lý thư viện, xây dựng cho bài Mock cuối kỳ Java Phase 1.

## Tech stack
- Java 17
- Maven
- MySQL 8 (JDBC thuần, không dùng Hibernate/JPA)
- JUnit 5

## Cấu trúc
```
src/main/java/com/library/
├── app          # Main, console menu
├── domain       # Entity (Book, Member, Loan...)
├── service      # Business logic
├── repository   # Interface + jdbc/ (implementation)
├── strategy     # Fine calculation strategies
├── factory      # Factory classes
├── exception    # Custom exceptions
└── util         # DB connection, helpers
docs/            # Tài liệu kỹ thuật
evidence/        # Bằng chứng theo task (task-01 … task-06)
```

## Build & test
```bash
mvn test
```

## Cấu hình database
Sẽ bổ sung ở Task 02 (schema, `db.properties`).

## Trạng thái
Xem [TASK_COMPLETION_REPORT.md](TASK_COMPLETION_REPORT.md).
