import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // Make sure your database is named 'inventorydb'
    private static final String URL = "jdbc:mysql://localhost:3306/inventorydb";
    private static final String USER = "root"; // replace with your MySQL username
    private static final String PASSWORD = "root2206"; // replace with your MySQL password

    public static Connection getConnection() {
        try {
            // Class.forName() is no longer needed for modern JDBC drivers
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Database Connected Successfully!");
            return conn;
        } catch (SQLException e) {
            System.out.println("Database Connection Failed!");
            e.printStackTrace();
        }
        return null;
    }
}