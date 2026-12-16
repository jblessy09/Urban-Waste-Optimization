

public class Main {

    public static void main(String[] args) {

        Login login = new Login();
        login.loadUsers();

        while (true) {
            ConsoleUI.menu("URBAN WASTE OPTIMIZATION", "Admin Login", "Driver Login",
                    "Public User Login", "Register New User", "Exit");
            int option = ConsoleUI.readInt("Enter choice");

            if (option == 5) {
                ConsoleUI.info("Thank you. Goodbye!");
                return;
            }
            if (option == 4) {
                register(login);
                continue;
            }
            if (option < 1 || option > 3) {
                ConsoleUI.warn("Invalid choice.");
                continue;
            }

            String role = new String[]{"ADMIN", "DRIVER", "PUBLIC"}[option - 1];
            ConsoleUI.heading(role + " LOGIN");
            String username = ConsoleUI.readText("Username");
            String password = ConsoleUI.readText("Password");
            User user = login.authenticate(username, password);

            if (user == null || !user.role.equals(role)) {
                ConsoleUI.error("Invalid username or password for this login.");
                continue;
            }
            ConsoleUI.ok("Welcome " + user.fullName);

            if (role.equals("ADMIN")) {
                adminMenu();
            } else if (role.equals("DRIVER")) {
                new Driver(user.userId, user.username, user.password, user.fullName).showMenu();
            } else {
                new PublicUser(user.userId, user.username, user.password, user.fullName).showMenu();
            }
        }
    }

    private static void register(Login login) {
        ConsoleUI.heading("PUBLIC USER REGISTRATION");
        String name = ConsoleUI.readText("Full Name");
        String username = ConsoleUI.readText("Username (no spaces)");
        String password = ConsoleUI.readText("Password (min 6 characters)");
        if (username.contains(" ") || password.length() < 6) {
            ConsoleUI.error("Username has spaces or password is too short.");
        } else if (!password.equals(ConsoleUI.readLine("Confirm Password"))) {
            ConsoleUI.error("Passwords do not match.");
        } else {
            login.register(name, username, password);
        }
    }

    private static void adminMenu() {
                int choice;

                do {
                    ConsoleUI.menu("ADMIN DASHBOARD", "Manage Trucks", "Manage Areas",
                            "View Collection Records", "Generate Reports", "Optimize Truck Route",
                            "Automatic Truck Allocation", "View Priority Queue", "Track Trucks", "Logout");
                    choice = ConsoleUI.readInt("Enter choice");

                    switch (choice) {

                        case 1:
                            try {
                                var con = DBConnection.getConnection();
                                var st = con.createStatement();
                                var rs = st.executeQuery("SELECT * FROM trucks");

                                ConsoleUI.heading("TRUCK DETAILS");
                                var rows = new java.util.ArrayList<String[]>();
                                while (rs.next()) {
                                    rows.add(new String[]{rs.getString("truck_id"), "" + rs.getDouble("capacity"), "" + rs.getDouble("current_load"), rs.getString("status")});
                                }
                                ConsoleUI.table(rows, "Truck ID", "Capacity (kg)", "Load (kg)", "Status");

                                con.close();

                            } catch (Exception e) {
                                ConsoleUI.error(e.getMessage());
                            }
                            break;

                        case 2:
                            try {
                                var con = DBConnection.getConnection();
                                var st = con.createStatement();
                                var rs = st.executeQuery("SELECT * FROM areas");

                                ConsoleUI.heading("AREA DETAILS");
                                var rows = new java.util.ArrayList<String[]>();
                                while (rs.next()) {
                                    rows.add(new String[]{"" + rs.getInt("area_id"), rs.getString("area_name")});
                                }
                                ConsoleUI.table(rows, "Area ID", "Area Name");

                                con.close();

                            } catch (Exception e) {
                                ConsoleUI.error(e.getMessage());
                            }
                            break;

                        case 3:
                            CollectionDAO dao = new CollectionDAO();
                            dao.viewCollections();
                            break;

                        case 4:
                            Reports report = new Reports();
                            report.generateReport();
                            break;

                        case 5:
                            int source = ConsoleUI.readInt("Enter Starting Point ID");
                            int destination = ConsoleUI.readInt("Enter Destination Point ID");
                            try {
                                new RouteManager(new Graph()).loadAndGenerateRoute(source, destination);
                            } catch (NullPointerException e) {
                                ConsoleUI.error("No route available. Check the point IDs.");
                            }
                            break;

                        case 6:
                            Dispatcher dispatcher = new Dispatcher();
                            dispatcher.assignPendingRequest();
                            break;

                        case 7:
                            RequestQueue requestQueue = new RequestQueue();
                            requestQueue.loadPendingRequests();
                            requestQueue.displayPriorityOrder();
                            break;

                        case 8:
                            TruckTracker tracker = new TruckTracker();
                            tracker.displayTruckStatus();
                            break;

                        case 9:
                            ConsoleUI.ok("Logged out successfully.");
                            break;

                        

                        default:
                            ConsoleUI.warn("Invalid choice.");
                    }

                } while (choice != 9);
    }
}
