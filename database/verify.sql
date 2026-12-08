-- Verification queries for Task 02 evidence
USE library_db;

SELECT '1. Tables' AS step;
SHOW TABLES;

SELECT '2. Foreign keys' AS step;
SELECT TABLE_NAME, CONSTRAINT_NAME, REFERENCED_TABLE_NAME
FROM information_schema.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'library_db'
ORDER BY TABLE_NAME, CONSTRAINT_NAME;

SELECT '3. Books with category and authors (JOIN, N-N)' AS step;
SELECT b.id, b.title, c.name AS category, a.name AS author, b.available_copies, b.total_copies
FROM book b
JOIN category c ON c.id = b.category_id
JOIN book_author ba ON ba.book_id = b.id
JOIN author a ON a.id = ba.author_id
ORDER BY b.id;

SELECT '4. Active loans past due date (overdue, as of 2026-12-08)' AS step;
SELECT l.id, m.name AS member, m.member_type, b.title, l.due_date,
       DATEDIFF('2026-12-08', l.due_date) AS days_overdue
FROM loan l
JOIN member m ON m.id = l.member_id
JOIN book b ON b.id = l.book_id
WHERE l.return_date IS NULL AND l.due_date < '2026-12-08';

SELECT '5. Loans per member' AS step;
SELECT m.name, COUNT(l.id) AS total_loans, SUM(l.return_date IS NULL) AS active_loans
FROM member m LEFT JOIN loan l ON l.member_id = m.id
GROUP BY m.id, m.name;
