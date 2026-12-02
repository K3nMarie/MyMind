package database;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

import javax.swing.table.DefaultTableModel;

import moodtracker.MoodTrackerFunc;

/* MANEJA LAS FUNCIONES DE LA BASE DE DATOS */
public class DatabaseManager {

    //
    //
    // TASKS

    //Inserta una nueva tarea
    public boolean addTask(String name, String desc, String status, String type, LocalDate dueDate) {

        String sql = "INSERT INTO tasks (task_name, task_description, task_status, task_type, due_date) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setString(2, desc);
            stmt.setString(3, status);
            stmt.setString(4, type);
            stmt.setDate(5, Date.valueOf(dueDate));

            stmt.executeUpdate();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //Carga todas las tareas
    public void loadTasks(DefaultTableModel model) {

        String sql = "SELECT * FROM tasks ORDER BY due_date ASC, id ASC";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("task_name"),
                    rs.getString("task_description"),
                    timemanagement.Formatters.fmtDate(rs.getDate("due_date").toLocalDate()),
                    rs.getString("task_status"),
                    rs.getString("task_type")
                });
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
  //Elimina una tarea por su ID
    public void deleteTask(int id) {

        String sql = "DELETE FROM tasks WHERE id = ?";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //
    //
    // MOODTRACKER

    //Guarda un estado de ánimo
    public void logMood(String mood) {

        String sql = "INSERT INTO moodtracker (mood_time, mood) VALUES (?, ?)";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            stmt.setString(2, mood);

            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //Obtiene lista de moods
    public List<MoodTrackerFunc.MoodEntry> getMoods() {

        List<MoodTrackerFunc.MoodEntry> list = new ArrayList<>();

        String sql = "SELECT id, mood, mood_time FROM moodtracker ORDER BY mood_time ASC";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(new MoodTrackerFunc.MoodEntry(
                    rs.getInt("id"),
                    rs.getTimestamp("mood_time").toLocalDateTime(),
                    rs.getString("mood")
                ));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    //
    //
    // JOURNAL

    //Inserta una nueva entrada
    public static void logEntry(String title, String content, LocalDate date) {

        String sql = "INSERT INTO journal (title, content, entry_date) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, title);
            stmt.setString(2, content);
            stmt.setDate(3, Date.valueOf(date));

            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //Actualiza una entrada existente
    public static void updateEntry(int id, String title, String content) {

        String sql = "UPDATE journal SET title = ?, content = ? WHERE id = ?";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, title);
            stmt.setString(2, content);
            stmt.setInt(3, id);

            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //
    //
    // ESQUEMA (portado de Gitflow/database/schema.sql, version MySQL)

    //Crea las tablas si no existen (la app no traia esquema)
    public static void initSchema() {

        String[] statements = {
            "CREATE TABLE IF NOT EXISTS tasks ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, task_name VARCHAR(255) NOT NULL, "
                + "task_description TEXT, task_status VARCHAR(30) NOT NULL DEFAULT 'sin hacer', "
                + "task_type VARCHAR(30) NOT NULL DEFAULT 'Fluida', due_date DATE NOT NULL)",
            "CREATE TABLE IF NOT EXISTS moodtracker ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, mood_time DATETIME NOT NULL, mood VARCHAR(100) NOT NULL)",
            "CREATE TABLE IF NOT EXISTS journal ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(255) NOT NULL DEFAULT '', "
                + "content TEXT, entry_date DATE NOT NULL UNIQUE)",
            "CREATE TABLE IF NOT EXISTS time_entries ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, entry_date DATE NOT NULL, "
                + "study_seconds INT NOT NULL DEFAULT 0, break_seconds INT NOT NULL DEFAULT 0)"
        };

        try (Connection conn = DatabaseConnector.getConnection();
             Statement st = conn.createStatement()) {

            for (String sql : statements) {
                st.execute(sql);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //
    //
    // ESTADO DE TAREAS (Gitflow: Task::setStatus)

    public static final String[] TASK_STATUSES = { "sin hacer", "en progreso", "hecho" };

    //Cambia el estado de una tarea
    public boolean setTaskStatus(int id, String status) {

        String sql = "UPDATE tasks SET task_status = ? WHERE id = ?";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //
    //
    // EVENTOS DEL CALENDARIO (Gitflow: Event::forRange = journal + tareas con fecha limite)

    //Devuelve, por fecha, las etiquetas de journal y tareas dentro del rango (inclusivo)
    public Map<LocalDate, List<String>> getEvents(LocalDate from, LocalDate to) {

        Map<LocalDate, List<String>> events = new LinkedHashMap<>();

        String journalSql = "SELECT entry_date, title FROM journal WHERE entry_date BETWEEN ? AND ? ORDER BY entry_date";
        String taskSql = "SELECT due_date, task_name FROM tasks WHERE due_date BETWEEN ? AND ? ORDER BY id";

        try (Connection conn = DatabaseConnector.getConnection()) {

            try (PreparedStatement stmt = conn.prepareStatement(journalSql)) {
                stmt.setDate(1, Date.valueOf(from));
                stmt.setDate(2, Date.valueOf(to));
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        String title = rs.getString("title");
                        events.computeIfAbsent(rs.getDate("entry_date").toLocalDate(), k -> new ArrayList<>())
                              .add("Diario: " + (title == null || title.isEmpty() ? "(sin título)" : title));
                    }
                }
            }

            try (PreparedStatement stmt = conn.prepareStatement(taskSql)) {
                stmt.setDate(1, Date.valueOf(from));
                stmt.setDate(2, Date.valueOf(to));
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        events.computeIfAbsent(rs.getDate("due_date").toLocalDate(), k -> new ArrayList<>())
                              .add("Tarea: " + rs.getString("task_name"));
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return events;
    }

    //
    //
    // HISTORIAL DE ESTUDIO (Gitflow: TimeEntry)

    //Guarda el tiempo real de estudio/descanso de una sesion
    public boolean recordTimeEntry(int studySeconds, int breakSeconds) {

        String sql = "INSERT INTO time_entries (entry_date, study_seconds, break_seconds) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDate(1, Date.valueOf(LocalDate.now()));
            stmt.setInt(2, studySeconds);
            stmt.setInt(3, breakSeconds);
            stmt.executeUpdate();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    //Carga las sesiones recientes: fecha, estudio, descanso
    public void loadTimeEntries(DefaultTableModel model, int limit) {

        String sql = "SELECT entry_date, study_seconds, break_seconds FROM time_entries ORDER BY id DESC LIMIT ?";

        try (Connection conn = DatabaseConnector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                        timemanagement.Formatters.fmtDate(rs.getDate("entry_date").toLocalDate()),
                        timemanagement.Formatters.fmtDuration(rs.getInt("study_seconds")),
                        timemanagement.Formatters.fmtDuration(rs.getInt("break_seconds"))
                    });
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //
    //
    // ESTADISTICAS (Gitflow: StatisticsService::summary)

    public static class Stats {
        public int tasksTotal, tasksPending, tasksDone, moodCount, journalCount, sessions;
        public long studySeconds;
        public String topMood;
    }

    public Stats getStats() {

        Stats st = new Stats();

        try (Connection conn = DatabaseConnector.getConnection();
             Statement s = conn.createStatement()) {

            try (ResultSet rs = s.executeQuery("SELECT task_status, COUNT(*) FROM tasks GROUP BY task_status")) {
                while (rs.next()) {
                    String status = rs.getString(1);
                    int c = rs.getInt(2);
                    st.tasksTotal += c;
                    if ("hecho".equals(status)) st.tasksDone += c; else st.tasksPending += c;
                }
            }
            try (ResultSet rs = s.executeQuery("SELECT mood, COUNT(*) c FROM moodtracker GROUP BY mood ORDER BY c DESC LIMIT 1")) {
                if (rs.next()) st.topMood = rs.getString(1);
            }
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM moodtracker")) {
                if (rs.next()) st.moodCount = rs.getInt(1);
            }
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM journal")) {
                if (rs.next()) st.journalCount = rs.getInt(1);
            }
            try (ResultSet rs = s.executeQuery("SELECT COALESCE(SUM(study_seconds),0), COUNT(*) FROM time_entries")) {
                if (rs.next()) { st.studySeconds = rs.getLong(1); st.sessions = rs.getInt(2); }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return st;
    }
}
