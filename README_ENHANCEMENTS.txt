URBAN WASTE OPTIMIZATION - CORRECTED ENHANCED BUILD

WHAT IS INCLUDED
1. Existing Java console application and MySQL JDBC integration are retained.
2. Driver Dashboard Option 1 displays routes assigned to the logged-in driver's truck.
3. Driver-to-driver assistance workflow:
   - A driver submits the waste quantity and pickup point that needs assistance.
   - All other drivers can view pending assistance requests.
   - Each driver sees their own truck's available capacity before choosing a request.
   - The application checks capacity again inside a database transaction before accepting.
   - A request can be accepted only once; competing accept attempts are rejected.
   - The accepted driver's route is calculated using the existing Graph/Dijkstra code.
   - The route is saved in truck_routes and displayed to the accepting driver.
   - The reserved waste quantity is added to the accepting truck's current_load.
   - The accepting driver can mark the assistance task completed; its route is then marked COMPLETED.
4. Added assistance_enhancements.sql for the required assistance_requests table columns.
5. Kept update_area_names.sql for optional area display-name updates.
6. DBConnection uses the UrbanWaste schema name used by this project.

DATABASE SETUP - IMPORTANT
1. Open MySQL Workbench and select the UrbanWaste schema.
2. Open and execute assistance_enhancements.sql ONCE. It extends the existing
   assistance_requests table. Do not run it repeatedly because it adds columns
   and indexes that already exist after the first successful run.
3. If you want the locality names shown in the earlier build, execute
   update_area_names.sql separately. This step is optional.
4. Ensure pickup_points and road_edges contain the points and road connections
   used by your test data.

HOW TO USE THE ASSISTANCE FEATURE
Requester driver:
1. Log in as a driver.
2. Select Request Assistance.
3. Enter the waste quantity in kg.
4. Enter the pickup point ID from pickup_points.
5. The request is saved with PENDING status.

Assisting driver:
1. Log in as a different driver.
2. Select View / Accept Assistance Requests.
3. Check your truck's available capacity and the request's waste quantity.
4. Enter the request ID to accept it.
5. The program calculates and displays the shortest path and distance, saves
   the route under your truck, and reserves the waste capacity.
6. Use View Assigned Route to view the saved route again.
7. After completing the task, select Complete Accepted Assistance.

ROUTE START-POINT LIMITATION
This is a database/graph-based demonstration, not live GPS tracking. If the
truck has an IN_PROGRESS route, its latest destination point is used as the
starting point. Otherwise, the first graph-connected pickup point in the
truck's assigned area is used as an area-based starting-point estimate.
The shortest route is only as accurate as the road_edges data entered in MySQL.
The sample road network must not be treated as verified real-world road data.

BUILD AND RUN (WINDOWS POWERSHELL, FROM THE Urban FOLDER)
  javac -cp ".;mysql-connector-j-26.10.0.jar" *.java
  java -cp ".;mysql-connector-j-26.10.0.jar" Main

The Java source files were compiled successfully during packaging. A live
MySQL integration test could not be run in this build environment; use the
migration and test steps above against your own UrbanWaste database.
