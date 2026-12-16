import java.sql.*;
import java.util.HashMap;

public class Login {

    HashMap<String, User> users = new HashMap<>();

    public void loadUsers() {
        try {
            Connection con = DBConnection.getConnection();

            String sql = "SELECT * FROM users";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                User user = new User(
                    rs.getInt("user_id"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getString("full_name"),
                    rs.getString("role")
                );

                users.put(user.username, user);
            }

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    public User authenticate(String username, String password) {
        User user = users.get(username);

        if (user != null && user.password.equals(password)) {
            return user;
        }

        return null;
    }

    public void register(String fullName, String username, String password) {
        String check = "SELECT user_id FROM users WHERE username = ?";
        String sql = "INSERT INTO users (username, password, full_name, role) VALUES (?, ?, ?, 'PUBLIC')";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement find = con.prepareStatement(check);
             PreparedStatement ps = con.prepareStatement(sql)) {

            find.setString(1, username);
            if (find.executeQuery().next()) {
                ConsoleUI.error("Username already exists.");
                return;
            }
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, fullName);
            ps.executeUpdate();

            users.clear();
            loadUsers();
            ConsoleUI.ok("Registration successful! Please use Public User Login.");

        } catch (Exception e) {
            ConsoleUI.error("Registration failed: " + e.getMessage());
        }
    }
}
