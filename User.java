public class User {
    int userId;
    String username;
    String password;
    String fullName;
    String role;

    User(int userId, String username, String password, String fullName, String role) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
    }
}