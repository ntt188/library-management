-- Sample data for demo and evidence
USE library_db;

INSERT INTO category (name) VALUES ('Programming'), ('Database'), ('Software Engineering');

INSERT INTO author (name) VALUES
    ('Joshua Bloch'), ('Robert C. Martin'), ('Erich Gamma'), ('Martin Fowler');

INSERT INTO book (isbn, title, publish_year, category_id, total_copies, available_copies) VALUES
    ('9780134685991', 'Effective Java', 2018, 1, 3, 2),
    ('9780132350884', 'Clean Code', 2008, 3, 2, 1),
    ('9780201633610', 'Design Patterns', 1994, 3, 2, 2),
    ('9780321127426', 'Patterns of Enterprise Application Architecture', 2002, 3, 1, 1);

INSERT INTO book_author (book_id, author_id) VALUES (1, 1), (2, 2), (3, 3), (4, 4);

INSERT INTO member (name, email, member_type, joined_date) VALUES
    ('Nguyen Van A', 'a.nguyen@example.com', 'STUDENT', '2026-01-10'),
    ('Tran Thi B', 'b.tran@example.com', 'TEACHER', '2026-02-15'),
    ('Le Van C', 'c.le@example.com', 'STUDENT', '2026-03-20');

-- Loans: 1 returned on time, 1 returned late (fine), 1 active, 1 active but overdue
INSERT INTO loan (book_id, member_id, borrow_date, due_date, return_date, fine_amount) VALUES
    (1, 1, '2026-11-01', '2026-11-15', '2026-11-10', 0.00),
    (3, 3, '2026-10-01', '2026-10-15', '2026-10-20', 5000.00),
    (1, 2, '2026-12-01', '2026-12-31', NULL, 0.00),
    (2, 1, '2026-11-10', '2026-11-24', NULL, 0.00);
