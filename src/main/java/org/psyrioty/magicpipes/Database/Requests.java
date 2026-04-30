package org.psyrioty.magicpipes.Database;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.psyrioty.magicpipes.magicpipes;
import org.psyrioty.magicpipes.Objects.Pipe;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Requests {

    private static Connection connection;

    private static String getJdbcUrl() {
        String fileName = magicpipes.getPlugin().getConfig().getString("database.file_name", "database.db");
        File dataFolder = new File(magicpipes.getPlugin().getDataFolder(), fileName);
        if (!dataFolder.getParentFile().exists()) dataFolder.getParentFile().mkdirs();
        return "jdbc:sqlite:" + dataFolder.getAbsolutePath();
    }

    public static synchronized void connect() {
        try {
            if (connection != null && !connection.isClosed()) return;
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(getJdbcUrl());
            createTables();
            Bukkit.getLogger().info("✅ SQLite Database connected!");
        } catch (SQLException | ClassNotFoundException e) {
            Bukkit.getLogger().severe("❌ Failed to connect to SQLite: " + e.getMessage());
        }
    }

    public static void updatePipeWeight(int dbId, int newWeight) {
        // SQL запрос на обновление конкретной строки по ID
        String sql = "UPDATE magicpipe_pipe SET weight = ? WHERE id = ?;";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {

            pstmt.setInt(1, newWeight); // Устанавливаем новый вес
            pstmt.setInt(2, dbId);      // Указываем, для какой трубы (по ID из базы)

            pstmt.executeUpdate();

        } catch (SQLException e) {
            Bukkit.getLogger().severe("Не удалось обновить weight в базе: " + e.getMessage());
        }
    }

    private static void createTables() {
        String pipesTable = "CREATE TABLE IF NOT EXISTS magicpipe_pipe (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "x INTEGER, y INTEGER, z INTEGER, world TEXT, type INTEGER, weight INTEGER DEFAULT 0);";

        String itemsTable = "CREATE TABLE IF NOT EXISTS magicpipe_items (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "base64 TEXT, pipe_id INTEGER, slot INTEGER," +
                "FOREIGN KEY(pipe_id) REFERENCES magicpipe_pipe(id));";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(pipesTable);
            stmt.execute(itemsTable);

            try {
                stmt.execute("ALTER TABLE magicpipe_pipe ADD COLUMN weight INTEGER DEFAULT 0;");
                Bukkit.getLogger().info("✅ Добавлена колонка 'weight' в таблицу magicpipe_pipe.");
            } catch (SQLException e) {
            }

        } catch (SQLException e) {
            Bukkit.getLogger().severe("❌ Error creating tables: " + e.getMessage());
        }
    }

    public static synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connect();
            }
        } catch (SQLException e) {
            Bukkit.getLogger().severe("❌ Connection check failed: " + e.getMessage());
        }
        return connection;
    }

    public static void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            Bukkit.getLogger().severe("❌ Failed to disconnect: " + e.getMessage());
        }
    }

    public static synchronized int createPipe(Pipe pipe) {
        String sql = "INSERT INTO magicpipe_pipe (x, y, z, world, type, weight) VALUES (?, ?, ?, ?, ?, ?)";
        int generatedId = -1;
        Connection conn = getConnection();
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, pipe.getX());
            stmt.setInt(2, pipe.getY());
            stmt.setInt(3, pipe.getZ());
            stmt.setString(4, pipe.getWorld().getName());
            stmt.setInt(5, pipe.getType());
            stmt.setInt(6, pipe.getWeight());
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    generatedId = rs.getInt(1);
                    pipe.setDbId(generatedId);
                }
            }
        } catch (SQLException e) {
            Bukkit.getLogger().info("MagicPipe createPipe() error: " + e.getMessage());
        }
        return generatedId;
    }

    public static List<Pipe> getAllPipes() {
        List<Pipe> pipes = new ArrayList<>();
        String sql = "SELECT * FROM magicpipe_pipe";

        Connection conn = getConnection();
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String worldName = rs.getString("world");
                World world = Bukkit.getWorld(worldName);

                if (world == null) {
                    Bukkit.getLogger().warning("⚠️ Мир " + worldName + " не найден для трубы ID " + rs.getInt("id"));
                    continue;
                }

                Pipe pipe = new Pipe(
                        rs.getInt("x"),
                        rs.getInt("y"),
                        rs.getInt("z"),
                        world,
                        (byte) rs.getInt("type"),
                        rs.getInt("id"),
                        rs.getInt("weight")
                );
                magicpipes.getPlugin().getPipes().add(pipe);
            }
            Bukkit.getLogger().info("✅ Все трубы загружены из SQLite.");
        } catch (SQLException e) {
            Bukkit.getLogger().info("MagicPipe getAllPipes() error: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
        }

        Bukkit.getScheduler().runTaskLater(magicpipes.getPlugin(), () -> {
            magicpipes.getPlugin().setStartPipes(true);
        }, 20L);

        return pipes;
    }

    public static synchronized void removePipe(Pipe pipe) {
        String sqlDeleteItems = "DELETE FROM magicpipe_items WHERE pipe_id = (SELECT id FROM magicpipe_pipe WHERE x=? AND y=? AND z=? AND world=?)";
        String sqlDeletePipe = "DELETE FROM magicpipe_pipe WHERE x=? AND y=? AND z=? AND world=?";

        Connection conn = getConnection();
        try {
            conn.setAutoCommit(false);

            try (PreparedStatement st1 = conn.prepareStatement(sqlDeleteItems)) {
                st1.setInt(1, pipe.getX());
                st1.setInt(2, pipe.getY());
                st1.setInt(3, pipe.getZ());
                st1.setString(4, pipe.getWorld().getName());
                st1.executeUpdate();
            }

            try (PreparedStatement st2 = conn.prepareStatement(sqlDeletePipe)) {
                st2.setInt(1, pipe.getX());
                st2.setInt(2, pipe.getY());
                st2.setInt(3, pipe.getZ());
                st2.setString(4, pipe.getWorld().getName());
                st2.executeUpdate();
            }

            conn.commit();
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.rollback();
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ex) {
            }
            Bukkit.getLogger().severe("❌ MagicPipe removePipe() error: " + e.getMessage());
        }
    }

    public static synchronized void itemsAdd(Pipe pipe, List<String> base64List, List<Integer> slot) {
        String sqlGetId = "SELECT id FROM magicpipe_pipe WHERE x=? AND y=? AND z=? AND world=?";
        String sqlDelete = "DELETE FROM magicpipe_items WHERE pipe_id=?";
        String sqlInsert = "INSERT INTO magicpipe_items (base64, pipe_id, slot) VALUES (?, ?, ?)";

        Connection conn = getConnection();
        try {
            int id = -1;
            try (PreparedStatement ps = conn.prepareStatement(sqlGetId)) {
                ps.setInt(1, pipe.getX());
                ps.setInt(2, pipe.getY());
                ps.setInt(3, pipe.getZ());
                ps.setString(4, pipe.getWorld().getName());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) id = rs.getInt("id");
                }
            }

            if (id == -1) return;

            conn.setAutoCommit(false);
            try (PreparedStatement psDel = conn.prepareStatement(sqlDelete)) {
                psDel.setInt(1, id);
                psDel.executeUpdate();
            }

            try (PreparedStatement psIns = conn.prepareStatement(sqlInsert)) {
                for (int i = 0; i < base64List.size(); i++) {
                    psIns.setString(1, base64List.get(i));
                    psIns.setInt(2, id);
                    psIns.setInt(3, slot.get(i));
                    psIns.addBatch();
                }
                psIns.executeBatch();
            }
            conn.commit();
            conn.setAutoCommit(true);
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            Bukkit.getLogger().info("MagicPipe itemsAdd() error: " + e.getMessage());
        }
    }

    public static List<String> getAllItems(Pipe pipe) {
        List<String> base64List = new ArrayList<>();
        String sqlGetId = "SELECT id FROM magicpipe_pipe WHERE x=? AND y=? AND z=? AND world=?";
        String sqlItems = "SELECT slot, base64 FROM magicpipe_items WHERE pipe_id=?";

        Connection conn = getConnection();
        try {
            int id = -1;
            try (PreparedStatement psId = conn.prepareStatement(sqlGetId)) {
                psId.setInt(1, pipe.getX());
                psId.setInt(2, pipe.getY());
                psId.setInt(3, pipe.getZ());
                psId.setString(4, pipe.getWorld().getName());

                try (ResultSet rs = psId.executeQuery()) {
                    if (rs.next()) id = rs.getInt("id");
                }
            }

            if (id != -1) {
                try (PreparedStatement psItems = conn.prepareStatement(sqlItems)) {
                    psItems.setInt(1, id);
                    try (ResultSet rsItems = psItems.executeQuery()) {
                        while (rsItems.next()) {
                            base64List.add(rsItems.getInt("slot") + " " + rsItems.getString("base64"));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            Bukkit.getLogger().info("MagicPipe getAllItems() error: " + e.getMessage());
        }
        return base64List;
    }

    public static void removeItem(Pipe pipe) {
        String sqlGetId = "SELECT id FROM magicpipe_pipe WHERE x=? AND y=? AND z=? AND world=?";
        String sqlDeleteItems = "DELETE FROM magicpipe_items WHERE pipe_id=?";

        Connection conn = getConnection();
        try {
            int id = -1;
            try (PreparedStatement psId = conn.prepareStatement(sqlGetId)) {
                psId.setInt(1, pipe.getX());
                psId.setInt(2, pipe.getY());
                psId.setInt(3, pipe.getZ());
                psId.setString(4, pipe.getWorld().getName());
                try (ResultSet rs = psId.executeQuery()) {
                    if (rs.next()) id = rs.getInt("id");
                }
            }

            if (id != -1) {
                try (PreparedStatement psDel = conn.prepareStatement(sqlDeleteItems)) {
                    psDel.setInt(1, id);
                    psDel.executeUpdate();
                }
            }
        } catch (SQLException e) {
            Bukkit.getLogger().info("MagicPipe removeItem() error: " + e.getMessage());
        }
    }
}