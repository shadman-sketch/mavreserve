package edu.uta.mavreserve.db;

import edu.uta.mavreserve.service.AuthService;
import edu.uta.mavreserve.service.ReservationService;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Persistence layer: one embedded Apache Derby database stored in the "data" folder
 * next to where the app is started. Nothing to install: derby.jar is in lib/.
 *
 * The first run (or a reset) creates the 12 tables from schema.sql and loads demo data dated the
 * next day; the dates stay fixed until the next reset.
 */
public final class Database {

    private static Path dataDir;
    private static Connection conn;

    private Database() { }

    /** Open (and on first run create + seed) the database. reset=true wipes it first. */
    public static synchronized void open(boolean reset) {
        dataDir = Paths.get(System.getProperty("mavreserve.data", "data")).toAbsolutePath();
        try {
            Files.createDirectories(dataDir);
            System.setProperty("derby.stream.error.file", dataDir.resolve("derby.log").toString());
            Path dbDir = dataDir.resolve("mavreserve-db");
            if (reset) {
                deleteTree(dbDir);
            }
            conn = DriverManager.getConnection("jdbc:derby:" + dbDir + ";create=true");
            if (!tableExists("ROOMS")) {
                runSchema();
                seed();
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Could not open the MavReserve database in " + dataDir
                    + ". Is another copy of MavReserve already running?\n" + e.getMessage(), e);
        }
    }

    /** Wipe everything and start again with the demo data (used before presenting). */
    public static synchronized void reset() {
        close();
        open(true);
    }

    public static Connection get() {
        if (conn == null) {
            throw new IllegalStateException("Database is not open");
        }
        return conn;
    }

    /** Shut Derby down cleanly so the next start does not need recovery. */
    public static synchronized void close() {
        if (conn == null) {
            return;
        }
        try {
            conn.close();
        } catch (SQLException ignored) {
            // closing anyway
        }
        conn = null;
        try {
            DriverManager.getConnection("jdbc:derby:" + dataDir.resolve("mavreserve-db") + ";shutdown=true");
        } catch (SQLException expected) {
            // Derby always reports a successful shutdown as SQLState 08006.
        }
    }

    // ------------------------------------------------------------------ helpers

    public static Timestamp ts(LocalDateTime t) {
        return t == null ? null : Timestamp.valueOf(t);
    }

    public static LocalDateTime ldt(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    private static boolean tableExists(String name) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, name, new String[] {"TABLE"})) {
            return rs.next();
        }
    }

    private static void runSchema() throws SQLException, IOException {
        String sql;
        try (InputStream in = Database.class.getResourceAsStream("/edu/uta/mavreserve/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql is missing from the build (src/main/resources)");
            }
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String noComments = sql.lines()
                .map(line -> line.contains("--") ? line.substring(0, line.indexOf("--")) : line)
                .collect(Collectors.joining("\n"));
        try (Statement st = conn.createStatement()) {
            for (String statement : noComments.split(";")) {
                if (!statement.isBlank()) {
                    st.execute(statement.trim());
                }
            }
        }
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                Files.delete(p);
            }
        }
    }

    /** Set parameters; a null is sent with the column's own SQL type, as Derby requires. */
    public static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            if (args[i] == null) {
                ps.setNull(i + 1, ps.getParameterMetaData().getParameterType(i + 1));
            } else {
                ps.setObject(i + 1, args[i]);
            }
        }
    }

    /** Turns one result row into an object. */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /** Run a SELECT and map every row. */
    public static <T> java.util.List<T> query(String sql, RowMapper<T> mapper, Object... args) {
        try (PreparedStatement ps = get().prepareStatement(sql)) {
            bind(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                java.util.List<T> out = new java.util.ArrayList<>();
                while (rs.next()) {
                    out.add(mapper.map(rs));
                }
                return out;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database query failed: " + e.getMessage(), e);
        }
    }

    /** Run an UPDATE or DELETE; returns the number of rows changed. */
    public static int update(String sql, Object... args) {
        try (PreparedStatement ps = get().prepareStatement(sql)) {
            bind(ps, args);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Database update failed: " + e.getMessage(), e);
        }
    }

    /** INSERT for the service layer: same as insert(), but unchecked. */
    public static int add(String sql, Object... args) {
        try {
            return insert(sql, args);
        } catch (SQLException e) {
            throw new IllegalStateException("Database insert failed: " + e.getMessage(), e);
        }
    }

    /** Run several writes as one transaction: all of them land, or none does. */
    public static void inTransaction(Runnable work) {
        Connection c = get();
        try {
            c.setAutoCommit(false);
            try {
                work.run();
                c.commit();
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database transaction failed: " + e.getMessage(), e);
        }
    }

    /** Run an INSERT and return the new row's generated id. */
    public static int insert(String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = get().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, args);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    // ------------------------------------------------------------------ demo data

    private static void seed() throws SQLException {
        int bso = insert("INSERT INTO organizations (name) VALUES (?)", "Bangladesh Student Organization");
        int acm = insert("INSERT INTO organizations (name) VALUES (?)", "ACM Student Chapter");

        String pw = AuthService.hashPassword("demo1234");
        String userSql = "INSERT INTO users (org_id, email, password_hash, full_name, role) VALUES (?,?,?,?,?)";
        int farhan = insert(userSql, bso, "officer@mavreserve.test", pw, "Farhan M.", "officer");
        int okafor = insert(userSql, acm, "acm@mavreserve.test", pw, "M. Okafor", "officer");
        insert(userSql, null, "coordinator@mavreserve.test", pw, "J. Alvarez", "coordinator");
        insert(userSql, null, "admin@mavreserve.test", pw, "S. Rahman", "admin");
        insert(userSql, null, "student@mavreserve.test", pw, "T. Nguyen", "student");

        String roomSql = "INSERT INTO rooms (name, capacity) VALUES (?,?)";
        int ballroom = insert(roomSql, "Rio Grande Ballroom", 220);
        int paloDuro = insert(roomSql, "Palo Duro Lounge", 120);
        int guadalupe = insert(roomSql, "Guadalupe Room 200", 90);
        int concho = insert(roomSql, "Concho Room", 85);
        int redRiver = insert(roomSql, "Red River Room", 60);
        int sanSaba = insert(roomSql, "San Saba Room", 40);

        String eqSql = "INSERT INTO equipment (name, category) VALUES (?,?)";
        int projector = insert(eqSql, "Projector & screen", "AV");
        int mics = insert(eqSql, "Microphones", "AV");
        int stage = insert(eqSql, "Stage", "Furniture");
        int display = insert(eqSql, "Display", "AV");
        int phone = insert(eqSql, "Conference phone", "AV");
        int[][] links = {
            {ballroom, projector}, {ballroom, mics}, {ballroom, stage},
            {paloDuro, projector}, {paloDuro, mics}, {guadalupe, projector},
            {concho, display}, {redRiver, display}, {redRiver, phone}, {sanSaba, display},
        };
        for (int[] l : links) {
            insert("INSERT INTO room_equipment (room_id, equipment_id) VALUES (?,?)", l[0], l[1]);
        }

        // Four bookings tomorrow. The Hackathon Kickoff overlaps the approved Homecoming
        // Committee Setup in the ballroom, so the coordinator demo has a real conflict.
        LocalDate day = LocalDate.now().plusDays(1);
        LocalDateTime made = LocalDateTime.now().minusDays(3).withSecond(0).withNano(0);
        LocalDateTime decided = made.plusHours(26);
        Object[][] bookings = {
            {farhan, ballroom, "Homecoming Committee Setup", "Setup", 40, "07:00", "14:00", "approved"},
            {farhan, ballroom, "International Night", "Cultural", 200, "18:00", "21:00", "approved"},
            {okafor, ballroom, "Hackathon Kickoff", "Academic", 110, "09:00", "18:00", "pending"},
            {farhan, concho, "BSO General Meeting", "Meeting", 60, "17:00", "19:00", "pending"},
        };
        for (Object[] b : bookings) {
            boolean approved = "approved".equals(b[7]);
            int attendance = (Integer) b[4];
            int rid = insert(
                "INSERT INTO reservations (requester_id, room_id, event_title, event_type, attendance,"
                    + " start_time, end_time, status, created_at, decided_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
                b[0], b[1], b[2], b[3], attendance,
                ts(day.atTime(LocalTime.parse((String) b[5]))), ts(day.atTime(LocalTime.parse((String) b[6]))),
                b[7], ts(made), approved ? ts(decided) : null);
            insert("INSERT INTO setup_requests (reservation_id, layout, furniture, av_equipment, crew_estimate)"
                    + " VALUES (?,?,?,?,?)",
                rid, "Rounds", "20 tables, 160 chairs", "Projector, 2 microphones",
                ReservationService.estimateCrew(attendance, "Projector"));
            if (approved) {
                insert("INSERT INTO work_orders (reservation_id, generated_at) VALUES (?,?)", rid, ts(decided));
            }
        }
    }
}
