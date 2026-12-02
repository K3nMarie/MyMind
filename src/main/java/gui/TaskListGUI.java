package gui;


import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import database.DatabaseManager;

public class TaskListGUI extends JPanel {

    private JTextField txtTitulo, txtDesc, txtFecha, txtIdBorrar;
    private JTable table;
    private DefaultTableModel model;
    private JComboBox<String> comboTipo;
    private JComboBox<String> comboEstado;

    private Runnable onBack;

    //Constructor (inicializa UI y carga datos)
    public TaskListGUI(Runnable onBack) {
        this.onBack = onBack;

        setLayout(new BorderLayout(8, 8));

        createUI();
        actualizarTabla();
    }

    private void createUI() {


        JPanel topPanel = new JPanel(new GridLayout(2, 1, 5, 5));


        JPanel fila1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));

        txtTitulo = new JTextField(8);
        txtDesc = new JTextField(8);
        txtFecha = new JTextField(8);

        comboTipo = new JComboBox<>(new String[]{"Fluida", "Repetitiva"});
        JButton btnAgregar = new JButton("Agregar");

        btnAgregar.addActionListener(e -> accionBotonAgregar());

        fila1.add(new JLabel("Título:"));
        fila1.add(txtTitulo);
        fila1.add(new JLabel("Desc:"));
        fila1.add(txtDesc);
        fila1.add(new JLabel("Fecha:"));
        fila1.add(txtFecha);
        fila1.add(new JLabel("Tipo:"));
        fila1.add(comboTipo);
        fila1.add(btnAgregar);


        JPanel fila2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));

        txtIdBorrar = new JTextField(5);
        JButton btnBorrar = new JButton("Eliminar");

        btnBorrar.addActionListener(e -> borrarTarea());

        comboEstado = new JComboBox<>(DatabaseManager.TASK_STATUSES);
        JButton btnEstado = new JButton("Cambiar estado");
        btnEstado.addActionListener(e -> cambiarEstado());

        fila2.add(new JLabel("Estado:"));
        fila2.add(comboEstado);
        fila2.add(btnEstado);
        fila2.add(new JLabel("   ID:"));
        fila2.add(txtIdBorrar);
        fila2.add(btnBorrar);

        topPanel.add(fila1);
        topPanel.add(fila2);

        add(topPanel, BorderLayout.NORTH);

        
        model = new DefaultTableModel(
                new String[]{"ID", "Título", "Descripción", "Fecha", "Status", "Tipo"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; //las ediciones no se guardan en la base de datos
            }
        };

        table = new JTable(model);
        table.setRowHeight(22);
        table.setFillsViewportHeight(true);

        add(new JScrollPane(table), BorderLayout.CENTER);

        //bottom panel
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setPreferredSize(new Dimension(0, 45));

        JButton backButton = new JButton("Volver");
        backButton.addActionListener(e -> {
            if (onBack != null) onBack.run();
        });

        bottom.add(backButton);
        add(bottom, BorderLayout.SOUTH);
    }

    private void accionBotonAgregar() {

        String nombre = txtTitulo.getText();
        String desc = txtDesc.getText();
        String fecha = txtFecha.getText();
        String tipo = (String) comboTipo.getSelectedItem();

        if (nombre.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "El título no puede estar vacío");
            return;
        }

        String status = "sin hacer";

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        LocalDate dueDate;

        try {
            dueDate = LocalDate.parse(fecha, formatter);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Fecha inválida (DD/MM/YYYY)");
            return;
        }

        if (!new DatabaseManager().addTask(nombre.trim(), desc, status, tipo, dueDate)) {
            JOptionPane.showMessageDialog(this, "Error al guardar la tarea");
            return;
        }

        actualizarTabla();
        limpiarCampos();
    }

    //Cambia el estado de la tarea seleccionada en la tabla (Gitflow: TaskController::status)
    private void cambiarEstado() {

        int row = table.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una tarea de la tabla");
            return;
        }

        int id = (Integer) model.getValueAt(row, 0);

        if (!new DatabaseManager().setTaskStatus(id, (String) comboEstado.getSelectedItem())) {
            JOptionPane.showMessageDialog(this, "No se pudo cambiar el estado");
            return;
        }

        actualizarTabla();
    }

    private void borrarTarea() {

        try {
            String idText = txtIdBorrar.getText().trim();

            //Si no se escribe un ID, usa la fila seleccionada
            int id = idText.isEmpty() && table.getSelectedRow() >= 0
                ? (Integer) model.getValueAt(table.getSelectedRow(), 0)
                : Integer.parseInt(idText);

            DatabaseManager db = new DatabaseManager();
            db.deleteTask(id);

            actualizarTabla();
            txtIdBorrar.setText("");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "ID inválido");
        }
    }

    private void actualizarTabla() {

        model.setRowCount(0);

        DatabaseManager db = new DatabaseManager();
        db.loadTasks(model);

        //Refresca la UI despues de recargar datos
        model.fireTableDataChanged();
    }

    private void limpiarCampos() {
        txtTitulo.setText("");
        txtDesc.setText("");
        txtFecha.setText("");
    }
}
