import java.io.FileInputStream;
import java.sql.*;
import java.util.*;

/**
 * Task 09 helper (not part of src/): times the exact SQL used by the repositories on a large data set.
 * Reads db.properties for the connection (nothing is printed from it).
 * Usage: java -cp <mysql-connector-jar>:evidence/task-09 PerfSql src/main/resources/db.properties [after]
 * No second argument = the schema BEFORE the index fix (idx_loan_due_date); "after" = schema.sql with idx_loan_open_due.
 */
public class PerfSql {
    static Connection conn;

    static void run(String label, String sql, Object... params) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("EXPLAIN " + sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                System.out.printf("  EXPLAIN: type=%s key=%s rows(estimate)=%s Extra=%s%n",
                        rs.getString("type"), rs.getString("key"), rs.getString("rows"), rs.getString("Extra"));
            }
        }
        long[] ms = new long[30];
        int rowCount = 0;
        for (int i = -5; i < 30; i++) { // 5 warm-up runs, then 30 timed runs
            long t = System.nanoTime();
            int n = 0;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bind(ps, params);
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) { n++; } }
            }
            if (i >= 0) { ms[i] = (System.nanoTime() - t) / 1000; rowCount = n; }
        }
        Arrays.sort(ms);
        System.out.printf("%-58s rows=%-6d median=%8.2f ms  max=%8.2f ms%n", label, rowCount, ms[15] / 1000.0, ms[29] / 1000.0);
    }

    static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) { ps.setObject(i + 1, params[i]); }
    }

    public static void main(String[] a) throws Exception {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(a[0])) { p.load(in); }
        conn = DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.username"), p.getProperty("db.password"));

        try (Statement s = conn.createStatement()) {
            for (String t : new String[]{"book", "member", "loan"}) {
                try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + t)) { rs.next(); System.out.println("rows in " + t + ": " + rs.getInt(1)); }
            }
        }
        try (Statement s = conn.createStatement()) {
            for (String tb : new String[]{"book", "member", "loan"}) { s.execute("ANALYZE TABLE " + tb); } // fresh optimizer statistics
        }
        String cols = "id, book_id, member_id, borrow_date, due_date, return_date, fine_amount";
        String overdue = "SELECT " + cols + " FROM loan WHERE return_date IS NULL AND due_date < ? ORDER BY due_date";
        String active = "SELECT " + cols + " FROM loan WHERE member_id = ? AND return_date IS NULL ORDER BY id";
        String search = "SELECT id, isbn, title, category_id, total_copies, available_copies FROM book WHERE title LIKE ? ORDER BY title";
        String byIsbn = "SELECT 1 FROM book WHERE isbn = ?";
        java.sql.Date today = java.sql.Date.valueOf("2026-12-10");

        System.out.println("\n== A. With the indexes from schema.sql (statistics refreshed with ANALYZE TABLE) ==");
        run("A1 overdue loans, indexes of schema.sql", overdue, today);
        run("A2 active loans of one member (idx_loan_member)", active, 100);
        run("A3 book search title LIKE '%Perf Book 77%'", search, "%Perf Book 77%");
        run("A4 ISBN exists check (UNIQUE index)", byIsbn, "PERF-005000");

        if (a.length > 1 && a[1].equals("after")) { // schema.sql already contains idx_loan_open_due (return_date, due_date)
            System.out.println("\n== B. Control: idx_loan_open_due DROPPED (experiment, re-created after) ==");
            try (Statement s = conn.createStatement()) { s.execute("ALTER TABLE loan DROP INDEX idx_loan_open_due"); }
            try {
                run("B1 overdue loans, composite index dropped", overdue, today);
            } finally {
                try (Statement s = conn.createStatement()) { s.execute("ALTER TABLE loan ADD INDEX idx_loan_open_due (return_date, due_date)"); s.execute("ANALYZE TABLE loan"); }
            }
            System.out.println("\n== C. After re-creating the index ==");
            run("C1 overdue loans, composite index re-created", overdue, today);
            System.out.println("\n== D. Cost of opening a JDBC connection (the app opens one per query: no pool) ==");
            long[] tt = new long[20];
            for (int i = 0; i < 20; i++) {
                long s0 = System.nanoTime();
                try (Connection c = DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.username"), p.getProperty("db.password"))) { c.isValid(1); }
                tt[i] = (System.nanoTime() - s0) / 1000;
            }
            Arrays.sort(tt);
            System.out.printf("%-58s median=%8.2f ms  max=%8.2f ms%n", "D1 open + close one connection", tt[10] / 1000.0, tt[19] / 1000.0);
            conn.close();
            return;
        }
        System.out.println("\n== B. Same overdue query with idx_loan_due_date DROPPED (experiment, index is re-created after) ==");
        try (Statement s = conn.createStatement()) { s.execute("ALTER TABLE loan DROP INDEX idx_loan_due_date"); }
        try {
            run("B1 overdue loans, no due_date index", overdue, today);
        } finally {
            try (Statement s = conn.createStatement()) { s.execute("ALTER TABLE loan ADD INDEX idx_loan_due_date (due_date)"); }
        }
        System.out.println("\n== C. After re-creating the index ==");
        run("C1 overdue loans, due_date index re-created", overdue, today);

        System.out.println("\n== E. Experiment: composite index (return_date, due_date), dropped again afterwards ==");
        try (Statement s = conn.createStatement()) { s.execute("ALTER TABLE loan ADD INDEX idx_exp_open_due (return_date, due_date)"); s.execute("ANALYZE TABLE loan"); }
        try {
            run("E1 overdue loans with (return_date, due_date)", overdue, today);
        } finally {
            try (Statement s = conn.createStatement()) { s.execute("ALTER TABLE loan DROP INDEX idx_exp_open_due"); }
        }

        System.out.println("\n== D. Cost of opening a JDBC connection (the app opens one per query: no pool) ==");
        long[] t = new long[20];
        for (int i = 0; i < 20; i++) {
            long s0 = System.nanoTime();
            try (Connection c = DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.username"), p.getProperty("db.password"))) { c.isValid(1); }
            t[i] = (System.nanoTime() - s0) / 1000;
        }
        Arrays.sort(t);
        System.out.printf("%-58s median=%8.2f ms  max=%8.2f ms%n", "D1 open + close one connection", t[10] / 1000.0, t[19] / 1000.0);
        conn.close();
    }
}
