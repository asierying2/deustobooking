
package es.deusto.deustobooking.gui.admin;

import es.deusto.deustobooking.gui.EstiloVentanas;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import es.deusto.deustobooking.obj.Habitacion;
import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;

public class GestionHabitacionesPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private DefaultTableModel modelo;
    private JTable tabla;
    private JComboBox<String> comboTipo;
    private JComboBox<String> comboEstado;

    public GestionHabitacionesPanel() {

        setLayout(new BorderLayout(0, 8));

        //Le he pedido ayuda a la IA para organizar mejor esta parte y recomienda crear un panel para poder tener el titulo y los filtros en una misma zona
        JPanel superior = new JPanel(new BorderLayout(0, 8));

        JLabel titulo = new JLabel("Gestión de habitaciones y precios");

        superior.add(titulo, BorderLayout.NORTH);
        superior.add(crearFiltros(), BorderLayout.SOUTH);

        add(superior, BorderLayout.NORTH);

        crearTabla();
        crearBotones();
    }

    private JPanel crearFiltros() {

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JLabel labelTipo = new JLabel("Tipo :");
        JLabel labelEstado = new JLabel("Estado :");

        comboTipo = new JComboBox<>(new String[] {
            "Todos",
            "Individual",
            "Doble estándar",
            "Doble superior",
            "Suite"
        });

        comboEstado = new JComboBox<>(new String[] {
            "Todas",
            "Activa",
            "Inactiva"
        });

        comboTipo.addActionListener(e -> {
            cargarHabitaciones();
        });

        comboEstado.addActionListener(e -> {
            cargarHabitaciones();
        });

        filtros.add(labelTipo);
        filtros.add(comboTipo);
        filtros.add(labelEstado);
        filtros.add(comboEstado);

        return filtros;
    }

    private void crearTabla() {

        String[] columnas = {
            "Nº", "Tipo", "Cap.", "Precio/Noche", "Estado"
        };

        modelo = new DefaultTableModel(columnas, 0);

        tabla = new JTable(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        EstiloVentanas.prepararTabla(tabla);

        tabla.setDefaultEditor(Object.class, null);

        add(new JScrollPane(tabla), BorderLayout.CENTER);

        cargarHabitaciones();
    }

    private void cargarHabitaciones() {

        ConexionBD conexionBD = new ConexionBD();

        try {

            conexionBD.initBD("resources/db/deustobooking.db");

            HabitacionesDAO habDAO =
                    new HabitacionesDAO(conexionBD.getConnection());

            List<Habitacion> habitaciones =
                    habDAO.obtenerHabitaciones();

            String tipoSeleccionado = (String) comboTipo.getSelectedItem();
            String estadoSeleccionado = (String) comboEstado.getSelectedItem();

            modelo.setRowCount(0);

            for (Habitacion h : habitaciones) {

                if (!tipoSeleccionado.equals("Todos")
                        && !h.getTipo().startsWith(tipoSeleccionado)) {
                    continue;
                }

                if (estadoSeleccionado.equals("Activa")
                        && !h.isDisponible()) {
                    continue;
                }

                if (estadoSeleccionado.equals("Inactiva")
                        && h.isDisponible()) {
                    continue;
                }

                Object[] fila = {
                    h.getNumero(),
                    h.getTipo(),
                    h.getCapacidad(),
                    h.getPrecioNoche(),
                    h.isDisponible() ? "Activa" : "Inactiva"
                };

                modelo.addRow(fila);
            }

        } catch (ClassNotFoundException | SQLException e) {

            JOptionPane.showMessageDialog(this,
                    "Error al cargar las habitaciones: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);

        } finally {

            try {
                conexionBD.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void darDeBajaHabitacion() {
        int fila = tabla.getSelectedRow();

        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona una habitación.");
            return;
        }

        int numero = (Integer) tabla.getValueAt(fila, 0);

        if ("Inactiva".equals(tabla.getValueAt(fila, 4))) {
            JOptionPane.showMessageDialog(this, "La habitación ya está de baja.");
            return;
        }

        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Dar de baja la habitación " + numero + "? Sus reservas se conservarán.",
                "Confirmar baja", JOptionPane.YES_NO_OPTION);

        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        ConexionBD conexionBD = new ConexionBD();

        try {
            conexionBD.initBD("resources/db/deustobooking.db");
            HabitacionesDAO habDAO = new HabitacionesDAO(conexionBD.getConnection());

            if (!habDAO.darDeBajaHabitacion(numero)) {
                JOptionPane.showMessageDialog(this,
                        "La habitación ya está de baja o no existe. Se actualizará la tabla.");
            }

            cargarHabitaciones();
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Error al dar de baja la habitación: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            try {
                conexionBD.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void crearBotones() {

        JPanel botones = EstiloVentanas.crearBarraBotones();

        JButton botonNueva = new JButton("Nueva");
        JButton botonEditar = new JButton("Editar");
        JButton botonBaja = new JButton("Dar de baja");
        JButton botonActualizar = new JButton("Actualizar");

        botonBaja.addActionListener(e -> {
            darDeBajaHabitacion();
        });

        botonActualizar.addActionListener(e -> {
            cargarHabitaciones();
        });

        botones.add(botonNueva);
        botones.add(botonEditar);
        botones.add(botonBaja);
        botones.add(botonActualizar);

        add(botones, BorderLayout.SOUTH);
    }
}
