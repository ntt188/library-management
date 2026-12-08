-- Each statement below MUST FAIL. Run them one by one (mysql --force) to show constraints work.
USE library_db;

-- Duplicate ISBN -> UNIQUE violation
INSERT INTO book (isbn, title, category_id, total_copies, available_copies)
VALUES ('9780134685991', 'Duplicate ISBN', 1, 1, 1);

-- Available copies > total copies -> CHECK violation
INSERT INTO book (isbn, title, category_id, total_copies, available_copies)
VALUES ('0000000000001', 'Too many available', 1, 1, 5);

-- Unknown category -> FOREIGN KEY violation
INSERT INTO book (isbn, title, category_id, total_copies, available_copies)
VALUES ('0000000000002', 'No such category', 999, 1, 1);

-- Loan with due_date before borrow_date -> CHECK violation
INSERT INTO loan (book_id, member_id, borrow_date, due_date)
VALUES (1, 1, '2026-12-10', '2026-12-01');

-- Delete a member that has loans -> FOREIGN KEY violation
DELETE FROM member WHERE id = 1;

-- Invalid member type -> ENUM violation
INSERT INTO member (name, email, member_type, joined_date)
VALUES ('X', 'x@example.com', 'ALIEN', '2026-12-01');
