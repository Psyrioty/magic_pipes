package org.psyrioty.magicpipes.Database;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipePosition;
import org.psyrioty.magicpipes.magicpipes;

import java.io.File;
import java.sql.*;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

public final class Requests {
    private static Connection connection;
    private static ExecutorService writer;

    public static void connect() {
        magicpipes plugin = magicpipes.getPlugin();
        String fileName = plugin.getConfig().getString("database.file_name", "database.db");
        File file = new File(plugin.getDataFolder(), fileName);
        file.getParentFile().mkdirs();
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE TABLE IF NOT EXISTS magicpipe_pipe (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "x INTEGER, y INTEGER, z INTEGER, world TEXT, type INTEGER, weight INTEGER DEFAULT 0)");
                stmt.execute("CREATE TABLE IF NOT EXISTS magicpipe_items (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "base64 TEXT, pipe_id INTEGER, slot INTEGER," +
                        "FOREIGN KEY(pipe_id) REFERENCES magicpipe_pipe(id))");
                try (ResultSet columns = connection.getMetaData().getColumns(null, null, "magicpipe_pipe", "weight")) {
                    if (!columns.next()) stmt.execute("ALTER TABLE magicpipe_pipe ADD COLUMN weight INTEGER DEFAULT 0");
                }
                stmt.execute("CREATE INDEX IF NOT EXISTS magicpipe_items_pipe ON magicpipe_items(pipe_id)");
            }
            loadPipes(plugin);
            // Serialize create, filter changes and removal even on rapid pipe replacement.
            writer = Executors.newSingleThreadExecutor(Thread.ofPlatform().name("magicpipes-sqlite").factory());
        } catch (SQLException | ClassNotFoundException e) {
            throw new IllegalStateException("Не удалось загрузить базу труб", e);
        }
    }

    // Runs during enable before listeners and ticking start. No chunk or block access.
    private static void loadPipes(magicpipes plugin) throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rows = stmt.executeQuery("SELECT * FROM magicpipe_pipe ORDER BY id");
             PreparedStatement items = connection.prepareStatement("SELECT slot, base64 FROM magicpipe_items WHERE pipe_id=?")) {
            while (rows.next()) {
                int id = rows.getInt("id");
                World world = Bukkit.getWorld(rows.getString("world"));
                if (world == null) {
                    plugin.getLogger().warning("Мир не найден для трубы ID " + id);
                    continue;
                }
                PipePosition pos = new PipePosition(world, rows.getInt("x"), rows.getInt("y"), rows.getInt("z"));
                Pipe pipe = new Pipe(pos, rows.getByte("type"), id, rows.getInt("weight"));
                if (pipe.getInventory() != null) {
                    items.setInt(1, id);
                    try (ResultSet filter = items.executeQuery()) {
                        while (filter.next()) pipe.loadFilter(filter.getInt("slot"), filter.getString("base64"));
                    } catch (Exception e) {
                        // An unreadable whitelist must not turn into an unrestricted collector.
                        plugin.getLogger().log(Level.SEVERE, "Не удалось прочитать фильтр трубы " + pos, e);
                        continue;
                    }
                }
                plugin.getPipes().put(pos, pipe);
            }
        }
        plugin.getLogger().info("Загружено труб: " + plugin.getPipes().size());
    }

    public static void disconnect() {
        if (writer != null) writer.close();
        try {
            if (connection != null) connection.close();
        } catch (SQLException e) {
            magicpipes.getPlugin().getLogger().log(Level.SEVERE, "Ошибка закрытия SQLite", e);
        }
    }

    @FunctionalInterface
    private interface Write {
        void execute() throws SQLException;
    }

    private static void submit(Write write) {
        writer.execute(() -> {
            try {
                write.execute();
            } catch (SQLException e) {
                magicpipes.getPlugin().getLogger().log(Level.SEVERE, "Ошибка записи в SQLite", e);
            }
        });
    }

    public static void createPipe(Pipe pipe) {
        PipePosition pos = pipe.position();
        String worldName = pos.world().getName();
        int weight = pipe.getWeight();
        submit(() -> {
            String sql = "INSERT INTO magicpipe_pipe (x, y, z, world, type, weight) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, pos.x());
                stmt.setInt(2, pos.y());
                stmt.setInt(3, pos.z());
                stmt.setString(4, worldName);
                stmt.setInt(5, pipe.getType());
                stmt.setInt(6, weight);
                stmt.executeUpdate();
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("SQLite не вернул ID трубы");
                    pipe.setDbId(rs.getInt(1));
                }
            }
        });
    }

    public static void updatePipeWeight(Pipe pipe, int weight) {
        submit(() -> {
            try (PreparedStatement stmt = connection.prepareStatement("UPDATE magicpipe_pipe SET weight=? WHERE id=?")) {
                stmt.setInt(1, weight);
                stmt.setInt(2, pipe.getDbId());
                stmt.executeUpdate();
            }
        });
    }

    public static void removePipe(Pipe pipe) {
        submit(() -> replaceItems(pipe.getDbId(), null));
    }

    public static void saveItems(Pipe pipe, Map<Integer, String> items) {
        submit(() -> replaceItems(pipe.getDbId(), items));
    }

    private static void replaceItems(int id, Map<Integer, String> items) throws SQLException {
        if (id < 0) throw new SQLException("Неизвестный ID трубы");
        connection.setAutoCommit(false);
        try {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM magicpipe_items WHERE pipe_id=?")) {
                delete.setInt(1, id);
                delete.executeUpdate();
            }
            if (items == null) {
                try (PreparedStatement delete = connection.prepareStatement("DELETE FROM magicpipe_pipe WHERE id=?")) {
                    delete.setInt(1, id);
                    delete.executeUpdate();
                }
            } else if (!items.isEmpty()) {
                String sql = "INSERT INTO magicpipe_items (pipe_id, slot, base64) VALUES (?, ?, ?)";
                try (PreparedStatement insert = connection.prepareStatement(sql)) {
                    for (var entry : items.entrySet()) {
                        insert.setInt(1, id);
                        insert.setInt(2, entry.getKey());
                        insert.setString(3, entry.getValue());
                        insert.addBatch();
                    }
                    insert.executeBatch();
                }
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }
}
