USE library_db;
-- For every book: available_copies must equal total_copies minus active (not returned) loans
SELECT b.id, b.title, b.total_copies, b.available_copies,
       COUNT(l.id) AS active_loans,
       IF(b.available_copies = b.total_copies - COUNT(l.id), 'OK', 'MISMATCH') AS consistent
FROM book b
LEFT JOIN loan l ON l.book_id = b.id AND l.return_date IS NULL
GROUP BY b.id, b.title, b.total_copies, b.available_copies
ORDER BY b.id;
SELECT id, book_id, member_id, borrow_date, due_date, return_date, fine_amount FROM loan ORDER BY id;
