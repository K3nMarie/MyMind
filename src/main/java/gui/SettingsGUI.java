package gui;

import java.awt.BorderLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import database.DatabaseManager;
import timemanagement.Formatters;

/* CONFIGURACION: resumen de estadisticas + historial de estudio (Gitflow: settings, dashboard y time/index) */
public class SettingsGUI extends JPanel {

    public SettingsGUI(Runnable onBack) {

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        DatabaseManager db = new DatabaseManager();
        DatabaseManager.Stats s = db.getStats();

        String html = "<html><body style='width:420px'>"
            + "<b>Tareas:</b> " + s.tasksTotal + " (" + s.tasksPending + " pendientes, " + s.tasksDone + " hechas)<br>"
            + "<b>Moods registrados:</b> " + s.moodCount
            + (s.topMood != null ? " (más frecuente: " + s.topMood + ")" : "") + "<br>"
            + "<b>Entradas de diario:</b> " + s.journalCount + "<br>"
            + "<b>Tiempo de estudio:</b> " + Formatters.fmtDuration(s.studySeconds)
            + " en " + s.sessions + " sesiones<br>"
            + "<b>Temporizador:</b> bloques de 30 min de estudio + 5 min de descanso"
            + "</body></html>";

        JLabel summary = new JLabel(html);
        summary.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        add(summary, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(new String[]{ "Fecha", "Estudio", "Descanso" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        db.loadTimeEntries(model, 20);

        JTable table = new JTable(model);
        table.setRowHeight(22);
        table.setFillsViewportHeight(true);

        JPanel center = new JPanel(new BorderLayout());
        center.setBorder(BorderFactory.createTitledBorder("Historial de estudio (últimas 20 sesiones)"));
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JButton back = new JButton("Volver");
        back.addActionListener(e -> { if (onBack != null) onBack.run(); });
        JPanel bottom = new JPanel();
        bottom.add(back);
        add(bottom, BorderLayout.SOUTH);
    }
}
