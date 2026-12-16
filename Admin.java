public class Admin extends User {

    Admin(int userId, String username, String password, String fullName) {
        super(userId, username, password, fullName, "ADMIN");
    }

    public void showMenu() {
        System.out.println("\n--- ADMIN MENU ---");
        System.out.println("1. Manage Trucks");
        System.out.println("2. Manage Areas");
        System.out.println("3. View Collection Records");
        System.out.println("4. Generate Reports");
        System.out.println("5. Logout");
    }
}