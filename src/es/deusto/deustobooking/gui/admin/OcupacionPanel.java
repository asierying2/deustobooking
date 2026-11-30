package es.deusto.deustobooking.gui.admin;

import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;
import es.deusto.deustobooking.db.ReservaDAO;
import es.deusto.deustobooking.gui.EstiloVentanas;
import es.deusto.deustobooking.obj.Habitacion;
import es.deusto.deustobooking.obj.Reserva;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

public class OcupacionPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private DefaultTableModel model;
    private JTable resultado;
    private JSpinner fechaInicio;
    private JSpinner fechaFin;
    private JButton botonActualizar;

    private JLabel ocupacionPerc;
    private JLabel noches;
    private JLabel ingresos;

    private JProgressBar barraProgreso;
    private JButton botonExportar;

    public OcupacionPanel() {
        setLayout(new BorderLayout(0, 8));

        JPanel superior = new JPanel();
        superior.setLayout(new BoxLayout(superior, BoxLayout.Y_AXIS));
        JLabel titulo = new JLabel("Ocupación y estadísticas básicas");
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        superior.add(titulo);

        // Initialization of components:
        fechaInicio = new JSpinner(new SpinnerDateModel());
        fechaInicio.setEditor(new JSpinner.DateEditor(fechaInicio, "dd/MM/yyyy"));
        fechaFin = new JSpinner(new SpinnerDateModel());
        fechaFin.setEditor(new JSpinner.DateEditor(fechaFin, "dd/MM/yyyy"));
        botonActualizar = new JButton("Actualizar");

        JPanel upperPanel = new JPanel();
        // Suggestion from AI: without stretching use FlowLayout
        upperPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        upperPanel.add(new JLabel("Periodo"));
        upperPanel.add(fechaInicio);
        upperPanel.add(fechaFin);
        upperPanel.add(botonActualizar);

        botonActualizar.addActionListener(e -> {
            actualizar();
        });

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new GridLayout(1, 3, 15, 0));
        ocupacionPerc = new JLabel("0 %");
        noches = new JLabel("0");
        ingresos = new JLabel("0 €");

        infoPanel.add(crearPanelInfo("Ocupación media", ocupacionPerc));
        infoPanel.add(crearPanelInfo("Noches reservadas", noches));
        infoPanel.add(crearPanelInfo("Ingresos previstos", ingresos));

        upperPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Aesthetic suggestion from AI: creates spaces between boxes
        superior.add(Box.createVerticalStrut(10));
        superior.add(upperPanel);
        superior.add(infoPanel);

        add(superior, BorderLayout.NORTH);

        String[] titulosColumnas = {"Fecha", "Ocupadas", "Disponibles", "Ocupación"};
        model = new DefaultTableModel(titulosColumnas, 0);
        resultado = new JTable(model);
        resultado.setDefaultEditor(Object.class, null);
        EstiloVentanas.prepararTabla(resultado);

        add(new JScrollPane(resultado),  BorderLayout.CENTER);

        JPanel buttomPanel = new JPanel(new BorderLayout(10, 0));
        barraProgreso = new JProgressBar(0, 100);
        barraProgreso.setStringPainted(true);
        barraProgreso.setString("Listo");

        botonExportar = new JButton("Exportar informe");
        botonExportar.addActionListener(e -> {
            exportarInforme();
        });

        buttomPanel.add(barraProgreso, BorderLayout.CENTER);
        buttomPanel.add(botonExportar, BorderLayout.EAST);

        add(buttomPanel, BorderLayout.SOUTH);
    }

    // Claude suggestion: add a function that performs the creation of info panels
    private JPanel crearPanelInfo(String titulo, JLabel valor) {
        JPanel infoPanelPart = new JPanel(new BorderLayout());
        // Here to match the style we proposed for the interface
        infoPanelPart.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.DARK_GRAY),
                BorderFactory.createEmptyBorder(10, 10,  10, 10)
        ));
        infoPanelPart.add(new JLabel(titulo), BorderLayout.NORTH);
        valor.setFont(valor.getFont().deriveFont(Font.PLAIN, 28f));
        infoPanelPart.add(valor, BorderLayout.CENTER);
        return infoPanelPart;
    }

    // Data update
    private void actualizar() {
        // Avoid errors when getting incorrect date formatting:
        try {
            fechaInicio.commitEdit();
            fechaFin.commitEdit();
        } catch (ParseException ex) {
            JOptionPane.showMessageDialog(this, "Fecha no válida!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Adapt date from USER'S timezone
        LocalDate fechaInicioGet = ((Date) fechaInicio.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate fechaFinGet = ((Date) fechaFin.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

        // Throw error if date end query is BEFORE initial date query
        if (fechaFinGet.isBefore(fechaInicioGet)) {
            JOptionPane.showMessageDialog(this, "La fecha fin no puede ser anterior a la inicial", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        ConexionBD conn = new ConexionBD();

        try {
            conn.initBD("resources/db/deustobooking.db");

            HabitacionesDAO habDAO = new HabitacionesDAO(conn.getConnection());
            List<Habitacion> habitaciones = habDAO.obtenerHabitaciones();

            ReservaDAO resDAO = new ReservaDAO(conn.getConnection());
            List<Reserva> reservas = resDAO.obtenerReservas();

            int available = 0;
            Map<Integer, Double> precios = new HashMap<>();
            for (Habitacion h : habitaciones) {
                if (h.isDisponible()) { available++; precios.put(h.getNumero(), h.getPrecioNoche()); }
            }

            model.setRowCount(0);
            int totalNights = 0;
            double totalIncome = 0.0d;
            double percentage = 0.0d;
            int numDays = 0;

            for (LocalDate day = fechaInicioGet; !day.isAfter(fechaFinGet); day = day.plusDays(1)) {
                int occupied = 0;
                for (Reserva r : reservas) {
                    if (r.isCancelada()) continue;
                    LocalDate entrada = LocalDate.parse(r.getFechaEntrada());
                    LocalDate salida = LocalDate.parse(r.getFechaSalida());

                    if (!day.isBefore(entrada) && day.isBefore(salida)) {
                        occupied++;
                        totalIncome += precios.getOrDefault(r.getNumeroHabitacion(), 0.0);
                    }
                }
                // ? between condition and : (then) = if
                double percentageTemp = (available == 0) ? 0 : occupied * 100.0 / available;

                // adding row to the table
                model.addRow(new Object[]{
                        day.format(fmt),
                        occupied,
                        available,
                        Math.round(percentageTemp) + " %",
                });

                totalNights += occupied;
                percentage += percentageTemp;
                numDays++;
            }
            ocupacionPerc.setText(Math.round(percentage / numDays) + " %");
            noches.setText(String.valueOf(totalNights));
            ingresos.setText(String.format("%.2f €", totalIncome));

        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this, "Error al obtener datos: " + e.getLocalizedMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Hay una reserva con formato de fecha INCORRECTA","Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            try {
                conn.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // Exports a csv report from the button:
    private void exportarInforme() {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No se ha actualizado los datos o no ha realizado la búsqueda.\nPulse ACTUALIZAR para realizar una búsqueda", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Here to create report, asks user where to save the file before continuing:
        JFileChooser ch = new JFileChooser();
        ch.setSelectedFile(new File("informe_ocupaciones.csv"));
        // if user cancells the save operation (by clicking close or the close button)
        if (ch.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichero = ch.getSelectedFile();

        List<String> lineas = new ArrayList<>();
        lineas.add("Fecha;Ocupadas;Disponibles;Ocupación");
        for (int fila = 0; fila < model.getRowCount(); fila++) {
            lineas.add(model.getValueAt(fila, 0) + ";" + model.getValueAt(fila, 1) + ";"
                    + model.getValueAt(fila, 2) + ";" + model.getValueAt(fila, 3));
        }
        lineas.add("");
        lineas.add("Ocupación media;" + ocupacionPerc.getText());
        lineas.add("Noches reservadas;" + noches.getText());
        lineas.add("Ingresos previstos;" + ingresos.getText());

        botonExportar.setEnabled(false);
        barraProgreso.setValue(0);
        barraProgreso.setString("Generando informe...");

        // Suggestion from AI: SwingWorker -> runs work on a DIFFERENT THREAD from main thread, so the window
        // doesn't freeze
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                try (PrintWriter pw = new PrintWriter(fichero, StandardCharsets.UTF_8)) {
                    for (int i = 0; i < lineas.size(); i++) {
                        pw.println(lineas.get(i));
                        setProgress((i + 1) * 100 / lineas.size());
                        Thread.sleep(50);
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                botonExportar.setEnabled(true);
                try {
                    get(); // rethrows any exception from doInBackground
                    barraProgreso.setString("Informe guardado");
                    JOptionPane.showMessageDialog(OcupacionPanel.this,
                            "Informe guardado en:\n" + fichero.getAbsolutePath());
                } catch (Exception e) {
                    barraProgreso.setString("Error");
                    JOptionPane.showMessageDialog(OcupacionPanel.this,
                            "Error al exportar: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        // Connects worker to the bar
        worker.addPropertyChangeListener(evt -> {
            if ("progress".equals(evt.getPropertyName())) {
                barraProgreso.setValue((Integer) evt.getNewValue());
            }
        });

        worker.execute();
    }
}