-- Task 06 follow-up: a separate database for the JDBC integration tests.
-- Run ONCE as a MySQL administrator (for example root, in MySQL Workbench). The application user cannot do this itself.
-- The tests drop and re-create every table in library_test, so it must never hold data you want to keep.
-- Nothing here touches library_db.
CREATE DATABASE IF NOT EXISTS library_test
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON library_test.* TO 'library_user'@'localhost';
