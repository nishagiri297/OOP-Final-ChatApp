import java.sql.*;
import java.util.*;

public class Database {
    private static final String URL = "jdbc:sqlite:chat.db";

    // make the table (only the first time)
    static void init() throws SQLException {
        try (Connection c = DriverManager.getConnection(URL);
             Statement st = c.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS messages ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "text TEXT NOT NULL, "
                    + "sent_at TEXT DEFAULT (datetime('now','localtime')))");
        }
    }

    // save one message (synchronized = one thread at a time)
    static synchronized void save(String text) {
        try (Connection c = DriverManager.getConnection(URL);
             PreparedStatement ps = c.prepareStatement("INSERT INTO messages(text) VALUES (?)")) {
            ps.setString(1, text);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    // get the last 20 messages, oldest first
    static synchronized List<String> history() {
        List<String> list = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(URL);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT text FROM messages ORDER BY id DESC LIMIT 20")) {
            while (rs.next()) list.add(0, rs.getString("text"));
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return list;
    }
}
