import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    // Remembers whether the success message was already shown
    private static boolean messageShown = false;

    public static Connection getConnection() {
        Connection con = null;

        try {
            String url = "jdbc:mysql://localhost:3306/UrbanWaste";
            String username = "root";
            String password = "JesusBlessy#_1809";

            con = DriverManager.getConnection(url, username, password);

            if (!messageShown) {
                System.out.println("Database Connected Successfully");
                messageShown = true;
            }

        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        return con;
    }
}