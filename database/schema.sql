-- Library Management System - MySQL 8 schema (Task 02: Database Design)
CREATE DATABASE IF NOT EXISTS library_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE library_db;

DROP TABLE IF EXISTS loan;
DROP TABLE IF EXISTS book_author;
DROP TABLE IF EXISTS book;
DROP TABLE IF EXISTS author;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS member;

CREATE TABLE category (
    id   INT          NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_category_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE author (
    id   INT          NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE book (
    id               INT          NOT NULL AUTO_INCREMENT,
    isbn             VARCHAR(20)  NOT NULL,
    title            VARCHAR(255) NOT NULL,
    publish_year     SMALLINT     NULL,
    category_id      INT          NOT NULL,
    total_copies     INT          NOT NULL,
    available_copies INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_book_isbn UNIQUE (isbn),
    CONSTRAINT fk_book_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT ck_book_total CHECK (total_copies >= 0),
    CONSTRAINT ck_book_available CHECK (available_copies >= 0 AND available_copies <= total_copies)
) ENGINE = InnoDB;

-- Many-to-many: a book can have several authors, an author can write several books
CREATE TABLE book_author (
    book_id   INT NOT NULL,
    author_id INT NOT NULL,
    PRIMARY KEY (book_id, author_id),
    CONSTRAINT fk_ba_book   FOREIGN KEY (book_id)   REFERENCES book (id)   ON DELETE CASCADE,
    CONSTRAINT fk_ba_author FOREIGN KEY (author_id) REFERENCES author (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE member (
    id          INT          NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    member_type ENUM ('STUDENT', 'TEACHER') NOT NULL DEFAULT 'STUDENT',
    joined_date DATE         NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_member_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE loan (
    id          INT           NOT NULL AUTO_INCREMENT,
    book_id     INT           NOT NULL,
    member_id   INT           NOT NULL,
    borrow_date DATE          NOT NULL,
    due_date    DATE          NOT NULL,
    return_date DATE          NULL,               -- NULL = still borrowed
    fine_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (id),
    CONSTRAINT fk_loan_book   FOREIGN KEY (book_id)   REFERENCES book (id),
    CONSTRAINT fk_loan_member FOREIGN KEY (member_id) REFERENCES member (id),
    CONSTRAINT ck_loan_dates  CHECK (due_date >= borrow_date),
    CONSTRAINT ck_loan_return CHECK (return_date IS NULL OR return_date >= borrow_date),
    CONSTRAINT ck_loan_fine   CHECK (fine_amount >= 0),
    INDEX idx_loan_member (member_id),
    INDEX idx_loan_book (book_id),
    INDEX idx_loan_open_due (return_date, due_date) -- serves "unreturned and overdue" (Task 09: 80 ms -> about 4 ms on 500k loans)
) ENGINE = InnoDB;
