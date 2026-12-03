package library;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;

/** SQLite connection + schema creation. The database file (library.db) is created next to where the app runs. */
public final class Database {
    private static final String URL = "jdbc:sqlite:library.db";

    private Database() { }

    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(URL);
        try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys = ON"); }
        return c;
    }

    public static String hash(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    public static void init() throws SQLException {
        try (Connection c = get(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS admins (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE, password_hash TEXT NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS categories (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS books (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, author TEXT NOT NULL, isbn TEXT, " +
                    "category_id INTEGER NOT NULL REFERENCES categories(id), " +
                    "total_copies INTEGER NOT NULL CHECK (total_copies >= 0), " +
                    "available_copies INTEGER NOT NULL CHECK (available_copies >= 0))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS students (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, roll_no TEXT NOT NULL UNIQUE, name TEXT NOT NULL, email TEXT)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS issues (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "book_id INTEGER NOT NULL REFERENCES books(id), " +
                    "student_id INTEGER NOT NULL REFERENCES students(id), " +
                    "issue_date TEXT NOT NULL, due_date TEXT NOT NULL, return_date TEXT, fine REAL NOT NULL DEFAULT 0)");

            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM admins")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO admins(username, password_hash) VALUES (?, ?)")) {
                        ps.setString(1, "admin");
                        ps.setString(2, hash("admin123"));
                        ps.executeUpdate();
                    }
                }
            }
        }
    }
}
