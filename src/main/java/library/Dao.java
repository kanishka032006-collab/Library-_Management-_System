package library;

import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** All database operations (JDBC, prepared statements, transactions for issue/return). */
public final class Dao {
    public static final int LOAN_DAYS = 14;          // default loan period
    public static final double FINE_PER_DAY = 2.0;   // fine for each day after the due date

    private Dao() { }

    // ---------- helpers ----------
    static List<Object[]> query(String sql, Object... p) throws Exception {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            try (ResultSet rs = ps.executeQuery()) {
                int n = rs.getMetaData().getColumnCount();
                List<Object[]> out = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                    out.add(row);
                }
                return out;
            }
        } catch (SQLException e) { throw friendly(e); }
    }

    static int update(String sql, Object... p) throws Exception {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            return ps.executeUpdate();
        } catch (SQLException e) { throw friendly(e); }
    }

    static Exception friendly(SQLException e) {
        String m = String.valueOf(e.getMessage());
        if (m.contains("UNIQUE")) return new Exception("That value already exists.");
        if (m.contains("FOREIGN KEY")) return new Exception("This record is in use by other records and cannot be removed.");
        if (m.contains("CHECK")) return new Exception("Invalid copies: total can't go below the number of copies currently issued.");
        return e;
    }

    public static double fineFor(LocalDate due, LocalDate returned) {
        long late = ChronoUnit.DAYS.between(due, returned);
        return late > 0 ? late * FINE_PER_DAY : 0;
    }

    // ---------- admin ----------
    public static boolean login(String user, String pass) throws Exception {
        return !query("SELECT 1 FROM admins WHERE username = ? AND password_hash = ?", user, Database.hash(pass)).isEmpty();
    }

    // ---------- categories ----------
    public static List<Object[]> categories() throws Exception {
        return query("SELECT c.id, c.name, COUNT(b.id) FROM categories c " +
                "LEFT JOIN books b ON b.category_id = c.id GROUP BY c.id, c.name ORDER BY c.name");
    }
    public static void addCategory(String name) throws Exception { update("INSERT INTO categories(name) VALUES (?)", name); }
    public static void renameCategory(int id, String name) throws Exception { update("UPDATE categories SET name = ? WHERE id = ?", name, id); }
    public static void deleteCategory(int id) throws Exception { update("DELETE FROM categories WHERE id = ?", id); }

    // ---------- books ----------
    public static List<Object[]> books(String q, boolean availableOnly) throws Exception {
        String like = "%" + q.trim() + "%";
        return query("SELECT b.id, b.title, b.author, b.isbn, c.name, b.total_copies, b.available_copies " +
                "FROM books b JOIN categories c ON c.id = b.category_id " +
                "WHERE (b.title LIKE ? OR b.author LIKE ? OR b.isbn LIKE ? OR c.name LIKE ?)" +
                (availableOnly ? " AND b.available_copies > 0" : "") + " ORDER BY b.title", like, like, like, like);
    }
    public static void addBook(String title, String author, String isbn, int categoryId, int copies) throws Exception {
        update("INSERT INTO books(title, author, isbn, category_id, total_copies, available_copies) VALUES (?,?,?,?,?,?)",
                title, author, isbn, categoryId, copies, copies);
    }
    public static void updateBook(int id, String title, String author, String isbn, int categoryId, int copies) throws Exception {
        // available changes by the same amount as total; CHECK constraint rejects going negative
        update("UPDATE books SET title=?, author=?, isbn=?, category_id=?, " +
                "available_copies = available_copies + (? - total_copies), total_copies = ? WHERE id = ?",
                title, author, isbn, categoryId, copies, copies, id);
    }
    public static void deleteBook(int id) throws Exception { update("DELETE FROM books WHERE id = ?", id); }

    /** {titles, total copies, available copies} */
    public static Object[] stats() throws Exception {
        return query("SELECT COUNT(*), COALESCE(SUM(total_copies),0), COALESCE(SUM(available_copies),0) FROM books").get(0);
    }

    // ---------- students ----------
    public static List<Object[]> students(String q) throws Exception {
        String like = "%" + q.trim() + "%";
        return query("SELECT id, roll_no, name, email FROM students WHERE roll_no LIKE ? OR name LIKE ? ORDER BY name", like, like);
    }
    public static void addStudent(String roll, String name, String email) throws Exception {
        update("INSERT INTO students(roll_no, name, email) VALUES (?,?,?)", roll, name, email);
    }
    public static void deleteStudent(int id) throws Exception { update("DELETE FROM students WHERE id = ?", id); }

    // ---------- issue / return ----------
    public static void issueBook(int bookId, int studentId, int days) throws Exception {
        try (Connection c = Database.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE books SET available_copies = available_copies - 1 WHERE id = ? AND available_copies > 0")) {
                    ps.setInt(1, bookId);
                    if (ps.executeUpdate() == 0) throw new Exception("No copies of this book are available.");
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT 1 FROM issues WHERE book_id = ? AND student_id = ? AND return_date IS NULL")) {
                    ps.setInt(1, bookId); ps.setInt(2, studentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) throw new Exception("This student already has this book.");
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO issues(book_id, student_id, issue_date, due_date) VALUES (?,?,?,?)")) {
                    LocalDate today = LocalDate.now();
                    ps.setInt(1, bookId); ps.setInt(2, studentId);
                    ps.setString(3, today.toString()); ps.setString(4, today.plusDays(days).toString());
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e instanceof SQLException s ? friendly(s) : e;
            }
        }
    }

    /** Returns the late fine charged. */
    public static double returnBook(int issueId) throws Exception {
        try (Connection c = Database.get()) {
            c.setAutoCommit(false);
            try {
                int bookId;
                LocalDate due;
                try (PreparedStatement ps = c.prepareStatement("SELECT book_id, due_date FROM issues WHERE id = ? AND return_date IS NULL")) {
                    ps.setInt(1, issueId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new Exception("This issue was already returned or does not exist.");
                        bookId = rs.getInt(1);
                        due = LocalDate.parse(rs.getString(2));
                    }
                }
                LocalDate today = LocalDate.now();
                double fine = fineFor(due, today);
                try (PreparedStatement ps = c.prepareStatement("UPDATE issues SET return_date = ?, fine = ? WHERE id = ?")) {
                    ps.setString(1, today.toString()); ps.setDouble(2, fine); ps.setInt(3, issueId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE books SET available_copies = available_copies + 1 WHERE id = ?")) {
                    ps.setInt(1, bookId);
                    ps.executeUpdate();
                }
                c.commit();
                return fine;
            } catch (Exception e) {
                c.rollback();
                throw e instanceof SQLException s ? friendly(s) : e;
            }
        }
    }

    /** Currently issued books with days late and fine accrued so far. */
    public static List<Object[]> activeIssues() throws Exception {
        return query("SELECT i.id, b.title, s.name, s.roll_no, i.issue_date, i.due_date, " +
                "MAX(0, CAST(julianday(date('now','localtime')) - julianday(i.due_date) AS INTEGER)) AS days_late, " +
                "MAX(0, CAST(julianday(date('now','localtime')) - julianday(i.due_date) AS INTEGER)) * ? AS fine " +
                "FROM issues i JOIN books b ON b.id = i.book_id JOIN students s ON s.id = i.student_id " +
                "WHERE i.return_date IS NULL ORDER BY i.due_date", FINE_PER_DAY);
    }

    /** Full issue/return history. status: All, Issued or Returned. */
    public static List<Object[]> history(String q, String status) throws Exception {
        String like = "%" + q.trim() + "%";
        String filter = "Issued".equals(status) ? " AND i.return_date IS NULL"
                : "Returned".equals(status) ? " AND i.return_date IS NOT NULL" : "";
        return query("SELECT i.id, b.title, s.name, s.roll_no, i.issue_date, i.due_date, i.return_date, i.fine, " +
                "CASE WHEN i.return_date IS NULL THEN 'Issued' ELSE 'Returned' END " +
                "FROM issues i JOIN books b ON b.id = i.book_id JOIN students s ON s.id = i.student_id " +
                "WHERE (b.title LIKE ? OR s.name LIKE ? OR s.roll_no LIKE ?)" + filter + " ORDER BY i.id DESC", like, like, like);
    }
}
