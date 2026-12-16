package org.example.singleton;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import org.example.models.*;
import org.example.factory.ResourceFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
public class DatabaseManager {

    private static DatabaseManager instance;

    private final String url = "jdbc:sqlite:campus.db";

    private DatabaseManager() {
        System.out.println("Database Manager Created");
    }

    // Singleton Pattern
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    // Database Connection
    public Connection getConnection() throws SQLException {

        Connection connection =
                DriverManager.getConnection(url);

        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        return connection;
    }

    // Create Tables
    public void createTables() throws SQLException {

        String usersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY,
                    name TEXT NOT NULL,
                    role TEXT NOT NULL,
                    trained INTEGER NOT NULL
                )
                """;

        String resourcesTable = """
                CREATE TABLE IF NOT EXISTS resources (
                    id INTEGER PRIMARY KEY,
                    name TEXT NOT NULL,
                    location TEXT NOT NULL,
                    capacity INTEGER NOT NULL,
                    type TEXT NOT NULL
                )
                """;

        String reservationsTable = """
                CREATE TABLE IF NOT EXISTS reservations (
                    id INTEGER PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    resource_id INTEGER NOT NULL,
                    start_time TEXT NOT NULL,
                    end_time TEXT NOT NULL,
                    status TEXT NOT NULL,
                    FOREIGN KEY (user_id) REFERENCES users(id),
                    FOREIGN KEY (resource_id) REFERENCES resources(id)
                )
                """;

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement()) {

            stmt.execute(usersTable);
            stmt.execute(resourcesTable);
            stmt.execute(reservationsTable);
            stmt.execute("""
        CREATE TABLE IF NOT EXISTS waitlist (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            resource_id INTEGER NOT NULL,
            UNIQUE(user_id, resource_id),
            FOREIGN KEY(user_id) REFERENCES users(id),
            FOREIGN KEY(resource_id) REFERENCES resources(id)
        )
        """);

            System.out.println("Tables created successfully!");
        }
    }

    // Add User
    public void addUser(User user) throws SQLException {

        String sql = """
                INSERT OR IGNORE INTO users
                (id, name, role, trained)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = getConnection();
             PreparedStatement stmt =
                     connection.prepareStatement(sql)) {

            stmt.setInt(1, user.getId());
            stmt.setString(2, user.getName());
            stmt.setString(3, user.getRole());
            stmt.setBoolean(4, user.isTrained());

            if (stmt.executeUpdate() > 0)
                System.out.println("User saved!");
            else
                System.out.println("User already exists!");
        }
    }

    // Add Resource
    public void addResource(Resource resource)
            throws SQLException {

        String sql = """
                INSERT OR IGNORE INTO resources
                (id, name, location, capacity, type)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = getConnection();
             PreparedStatement stmt =
                     connection.prepareStatement(sql)) {

            stmt.setInt(1, resource.getId());
            stmt.setString(2, resource.getName());
            stmt.setString(3, resource.getLocation());
            stmt.setInt(4, resource.getCapacity());
            stmt.setString(5, resource.getType());

            if (stmt.executeUpdate() > 0)
                System.out.println("Resource saved!");
            else
                System.out.println("Resource already exists!");
        }
    }

    // Check Availability
    public boolean isAvailable(int resourceId,
                               LocalDateTime start,
                               LocalDateTime end)
            throws SQLException {

        if (!start.isBefore(end))
            return false;

        String sql = """
                SELECT COUNT(*) FROM reservations
                WHERE resource_id = ?
                AND status IN ('Approved', 'Pending', 'CheckedIn')
                AND julianday(start_time) < julianday(?)
                AND julianday(end_time) > julianday(?)
                """;

        try (Connection connection = getConnection();
             PreparedStatement stmt =
                     connection.prepareStatement(sql)) {

            stmt.setInt(1, resourceId);
            stmt.setString(2, end.toString());
            stmt.setString(3, start.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getInt(1) == 0;
            }
        }
    }

    // Add Reservation and Prevent Double Booking
    public void addReservation(Reservation r)
            throws SQLException {

        if (!r.getStartTime().isBefore(r.getEndTime())) {
            throw new SQLException("Invalid reservation time");
        }

        String sql = """
                INSERT INTO reservations
                (id, user_id, resource_id, start_time,
                 end_time, status)
                SELECT ?, ?, ?, ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM reservations
                    WHERE resource_id = ?
                    AND status IN ('Approved', 'Pending', 'CheckedIn')
                    AND julianday(start_time) < julianday(?)
                    AND julianday(end_time) > julianday(?)
                )
                """;

        try (Connection connection = getConnection();
             PreparedStatement stmt =
                     connection.prepareStatement(sql)) {

            stmt.setInt(1, r.getId());
            stmt.setInt(2, r.getUser().getId());
            stmt.setInt(3, r.getResource().getId());
            stmt.setString(4, r.getStartTime().toString());
            stmt.setString(5, r.getEndTime().toString());
            stmt.setString(6, r.getStatus());

            stmt.setInt(7, r.getResource().getId());
            stmt.setString(8, r.getEndTime().toString());
            stmt.setString(9, r.getStartTime().toString());

            if (stmt.executeUpdate() > 0)
                System.out.println("Reservation saved!");
            else
                throw new SQLException("Resource already booked!");
        }
    }

    // Update Reservation Status
    public void updateReservationStatus(Reservation r)
            throws SQLException {

        String sql = """
                UPDATE reservations
                SET status = ?
                WHERE id = ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement stmt =
                     connection.prepareStatement(sql)) {

            stmt.setString(1, r.getStatus());
            stmt.setInt(2, r.getId());

            if (stmt.executeUpdate() > 0)
                System.out.println("Status updated!");
            else
                System.out.println("Reservation not found!");
        }
    }

    // Get All Users
    public ArrayList<User> getUsers() throws SQLException {

        ArrayList<User> users = new ArrayList<>();

        String sql = "SELECT * FROM users";

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {

                User user = new User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("role"),
                        rs.getBoolean("trained")
                );

                users.add(user);
            }
        }

        return users;
    }

    // Get All Resources using Factory Method
    public ArrayList<Resource> getResources()
            throws SQLException {

        ArrayList<Resource> resources = new ArrayList<>();

        String sql = "SELECT * FROM resources";

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {

                ResourceFactory factory;

                String type = rs.getString("type");

                if (type.equals("Lab"))
                    factory = new ResourceFactory.LabFactory();

                else if (type.equals("Equipment"))
                    factory = new ResourceFactory.EquipmentFactory();

                else if (type.equals("Study Room"))
                    factory = new ResourceFactory.RoomFactory();

                else
                    throw new SQLException("Unknown resource type");

                Resource resource = factory.createResource(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("location"),
                        rs.getInt("capacity")
                );

                resources.add(resource);
            }
        }

        return resources;
    }

    // Get User By ID
    public User getUserById(int id) throws SQLException {

        for (User user : getUsers()) {
            if (user.getId() == id)
                return user;
        }

        return null;
    }

    // Get Resource By ID
    public Resource getResourceById(int id)
            throws SQLException {

        for (Resource resource : getResources()) {
            if (resource.getId() == id)
                return resource;
        }

        return null;
    }

    // Get All Reservations
    public ArrayList<Reservation> getReservations()
            throws SQLException {

        ArrayList<Reservation> reservations =
                new ArrayList<>();

        String sql = "SELECT * FROM reservations";

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {

                Reservation r = new Reservation(
                        rs.getInt("id"),
                        getUserById(rs.getInt("user_id")),
                        getResourceById(rs.getInt("resource_id")),
                        LocalDateTime.parse(rs.getString("start_time")),
                        LocalDateTime.parse(rs.getString("end_time"))
                );

                String status = rs.getString("status");

                if (status.equals("Approved"))
                    r.approve();

                else if (status.equals("Rejected"))
                    r.reject();

                else if (status.equals("Cancelled"))
                    r.cancel();
                else if (status.equals("CheckedIn")) {
                    r.approve();
                    r.checkIn();
                }

                else if (status.equals("NoShow")) {
                    r.approve();
                    r.noShow();
                }

                else if (!status.equals("Pending"))
                    throw new SQLException("Unknown reservation status");

                reservations.add(r);
            }
        }

        return reservations;
    }

    // Get Reservation By ID
    public Reservation getReservationById(int id)
            throws SQLException {

        for (Reservation r : getReservations()) {
            if (r.getId() == id)
                return r;
        }

        return null;
    }
    public void addToWaitlist(int userId, int resourceId)
            throws SQLException {

        String sql = """
            INSERT OR IGNORE INTO waitlist
            (user_id, resource_id)
            VALUES (?, ?)
            """;

        try (Connection c = getConnection();
             PreparedStatement stmt = c.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setInt(2, resourceId);
            stmt.executeUpdate();
        }
    }

    public ArrayList<User> getWaitingUsers(int resourceId)
            throws SQLException {

        ArrayList<User> users = new ArrayList<>();

        String sql = """
            SELECT user_id FROM waitlist
            WHERE resource_id = ?
            ORDER BY id
            """;

        try (Connection c = getConnection();
             PreparedStatement stmt = c.prepareStatement(sql)) {

            stmt.setInt(1, resourceId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    users.add(getUserById(rs.getInt("user_id")));
                }
            }
        }

        return users;
    }
    public void createPasswordsTable() throws SQLException {

        String sql = """
            CREATE TABLE IF NOT EXISTS passwords (
                user_id INTEGER PRIMARY KEY,
                password TEXT NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id)
            )
            """;

        try (Connection connection = getConnection();
             Statement stmt = connection.createStatement()) {

            stmt.execute(sql);
        }
    }
    public void savePassword(int userId, String password)
            throws SQLException {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String sql = """
            INSERT OR IGNORE INTO passwords
            (user_id, password) VALUES (?, ?)
            """;

        try (Connection con = getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setString(2, encoder.encode(password));

            stmt.executeUpdate();
        }
    }
    public User login(int userId, String password)
            throws SQLException {

        String sql = "SELECT password FROM passwords WHERE user_id = ?";

        try (Connection con = getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (java.sql.ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {

                    BCryptPasswordEncoder encoder =
                            new BCryptPasswordEncoder();

                    if (encoder.matches(password, rs.getString("password"))) {
                        return getUserById(userId);
                    }
                }
            }
        }

        return null;
    }
}