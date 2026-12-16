import java.sql.*;

public class StaffCoordination {

    public void sendMessage(int senderId, int receiverId, String message) {

        try {
            Connection con = DBConnection.getConnection();

            String sql = "INSERT INTO driver_messages "
                       + "(sender_id, receiver_id, message) VALUES (?, ?, ?)";

            PreparedStatement ps = con.prepareStatement(sql);

            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            ps.setString(3, message);

            ps.executeUpdate();

            ConsoleUI.ok("Message sent successfully!");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    public void viewMessages(int userId) {

        try {
            Connection con = DBConnection.getConnection();

            String sql = """
                SELECT u.username, m.message, m.sent_at
                FROM driver_messages m
                JOIN users u ON m.sender_id = u.user_id
                WHERE m.receiver_id = ?
                ORDER BY m.sent_at
                """;

            PreparedStatement ps = con.prepareStatement(sql);
            ps.setInt(1, userId);

            ResultSet rs = ps.executeQuery();

            ConsoleUI.heading("RECEIVED MESSAGES");

            var rows = new java.util.ArrayList<String[]>();
            while (rs.next()) {
                rows.add(new String[]{"" + rs.getString("username"), "" + rs.getString("message"), "" + rs.getTimestamp("sent_at")});
            }
            ConsoleUI.table(rows, "From", "Message", "Time");

            con.close();

        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }
}