import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FlashcardManager {
    // Looks for the database file in the IntelliJ project root folder
    private static final String DB_URL = "jdbc:sqlite:identifier.sqlite";

    private Connection getConnection() throws SQLException {
        try {
            // Forces modern Java to load my downloaded library file
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("SQLite Driver missing from libraries: " + e.getMessage());
        }

        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    // Add a new Flashcard across the tables
    public boolean addFlashcard(String question, String answer, String categoryName) {
        // Abnormal validation checks
        if (question == null || question.trim().isEmpty() || answer == null || answer.trim().isEmpty()) {
            System.out.println("Error: Question and Answer fields cannot be blank.");
            return false;
        }
        if (categoryName == null || categoryName.trim().isEmpty()) {
            System.out.println("Error: Category field cannot be empty.");
            return false;
        }

        String findCategorySql = "SELECT category_id FROM Categories WHERE category_name = ?;";
        String insertQuestionSql = "INSERT INTO Questions(question_text, category_id) VALUES(?, ?);";
        String insertAnswerSql = "INSERT INTO Answers(question_id, answer_text) VALUES(?, ?);";
        String insertStatsSql = "INSERT INTO Statistics(question_id) VALUES(?);";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Transaction ensures matching linkages (Spec 2 Protection)

            int categoryId = -1;
            // Find or create category
            try (PreparedStatement ps = conn.prepareStatement(findCategorySql)) {
                ps.setString(1, categoryName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        categoryId = rs.getInt("category_id");
                    }
                }
            }

            if (categoryId == -1) {
                // Category doesn't exist yet, insert it
                String insertCatSql = "INSERT INTO Categories(category_name) VALUES(?);";
                try (PreparedStatement ps = conn.prepareStatement(insertCatSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, categoryName);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) categoryId = rs.getInt(1);
                    }
                }
            }

            // Insert Question
            int questionId = -1;
            try (PreparedStatement ps = conn.prepareStatement(insertQuestionSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, question);
                ps.setInt(2, categoryId);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) questionId = rs.getInt(1);
                }
            }

            // Insert Answer linked to Question ID
            try (PreparedStatement ps = conn.prepareStatement(insertAnswerSql)) {
                ps.setInt(1, questionId);
                ps.setString(2, answer);
                ps.executeUpdate();
            }

            // Initialize Statistics row
            try (PreparedStatement ps = conn.prepareStatement(insertStatsSql)) {
                ps.setInt(1, questionId);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            System.out.println("Database Error saving flashcard: " + e.getMessage());
            return false;
        }
    }

    // Delete a flashcard (Cascade handles Answers and Statistics automatic cleanup)
    public boolean deleteFlashcard(int questionId) {
        String sql = "DELETE FROM Questions WHERE question_id = ?;";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, questionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Abnormal Error: Could not delete row. " + e.getMessage());
            return false;
        }
    }

    //  Update Question Session Stats counters dynamically
    public void updateStatistics(int questionId, boolean isCorrect) {
        String updateStatsSql = isCorrect
                ? "UPDATE Statistics SET times_tested = times_tested + 1, times_correct = times_correct + 1 WHERE question_id = ?;"
                : "UPDATE Statistics SET times_tested = times_tested + 1 WHERE question_id = ?;";

        String updatePercentageSql = "UPDATE Statistics SET correct_percentage = (CAST(times_correct AS REAL) / times_tested) * 100 WHERE question_id = ? AND times_tested > 0;";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(updateStatsSql);
                 PreparedStatement ps2 = conn.prepareStatement(updatePercentageSql)) {

                ps1.setInt(1, questionId);
                ps1.executeUpdate();

                ps2.setInt(1, questionId);
                ps2.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) {
            System.out.println("Abnormal Error: Statistics modification failed. " + e.getMessage());
        }
    }

    // Reset Statistics markers completely
    public void resetStatistics(int questionId) {
        String sql = "UPDATE Statistics SET times_tested = 0, times_correct = 0, correct_percentage = 0.00 WHERE question_id = ?;";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, questionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Abnormal Error: Statistics reset failed. " + e.getMessage());
        }
    }

    // Dynamic SQL generation for complex Filtering and Sorting arrays
    public List<Flashcard> getFlashcards(String categoryFilter, String sortBy) {
        List<Flashcard> list = new ArrayList<>();

        String query = "SELECT q.question_id, q.question_text, a.answer_text, c.category_name, " +
                "s.times_tested, s.times_correct, s.correct_percentage " +
                "FROM Questions q " +
                "JOIN Answers a ON q.question_id = a.question_id " +
                "JOIN Categories c ON q.category_id = c.category_id " +
                "JOIN Statistics s ON q.question_id = s.question_id";

        // Filtering injection
        if (categoryFilter != null && !categoryFilter.trim().isEmpty()) {
            query += " WHERE c.category_name = ?";
        }

        // Sorting injection
        if ("category".equalsIgnoreCase(sortBy)) {
            query += " ORDER BY c.category_name ASC";
        } else if ("performance".equalsIgnoreCase(sortBy)) {
            query += " ORDER BY s.correct_percentage DESC";
        }

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {

            if (categoryFilter != null && !categoryFilter.trim().isEmpty()) {
                ps.setString(1, categoryFilter);
            }

            try (ResultSet rs = ps.executeQuery()) {
                // Spec 10: Safely map relational results into Java List structures
                while (rs.next()) {
                    list.add(new Flashcard(
                            rs.getInt("question_id"),
                            rs.getString("question_text"),
                            rs.getString("answer_text"),
                            rs.getString("category_name"),
                            rs.getInt("times_tested"),
                            rs.getInt("times_correct"),
                            rs.getDouble("correct_percentage")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("Abnormal Error: Program encountered corrupted schema layout. " + e.getMessage());
        }
        return list;
    }
}