package es.deusto.deustobooking.gui.admin;

import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;
import es.deusto.deustobooking.db.ReservaDAO;
import es.deusto.deustobooking.gui.EstiloVentanas;
import es.deusto.deustobooking.obj.Habitacion;
import es.deusto.deustobooking.obj.Reserva;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

//FUENTE-EXTERNA
//URL: ChatGPT
//ADAPTADO: conectar el resumen existente con SQLite y conservar su contador recursivo.
public class ResumenAdminPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String RUTA_BD = "resources/db/deustobooking.db";
    private static final int COL_RESERVA = 0;
    private static final int COL_ESTADO = 3;
    private static final String CANCELACION = "Cancelada";
    private static final String ESTADO_POR_DEFECTO = "Pendiente";

    private final Map<String, String> estadoAnterior = new HashMap<>();
    private List<Reserva> reservas = new ArrayList<>();
    private DefaultTableModel modelo;
    private JTable tabla;
    private JLabel contador;
    private JLabel habitacionesOcupadas;
    private JLabel ocupacion;
    private JLabel estadoCarga;
    private JButton botonVer;
    private JButton botonCancelar;
    private boolean datosCargados;

    public ResumenAdminPanel() {
        setLayout(new BorderLayout(0, 8));
        add(new JLabel("Resumen del administrador"), BorderLayout.NORTH);

        JPanel datos = new JPanel(new GridLayout(1, 3));
        habitacionesOcupadas = new JLabel("Reservadas hoy: 0/0");
        ocupacion = new JLabel("Ocupación: 0 %");
        contador = new JLabel("No canceladas: 0");
        datos.add(habitacionesOcupadas);
        datos.add(ocupacion);
        datos.add(contador);

        String[] columnas = {"Reserva", "Cliente", "Habitación", "Estado"};
        modelo = new DefaultTableModel(columnas, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columna) {
                if (columna == 2) {
                    return Integer.class;
                }
                return String.class;
            }
        };
        tabla = new JTable(modelo);
        EstiloVentanas.prepararTabla(tabla);
        tabla.setAutoCreateRowSorter(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        botonVer = new JButton("Ver reserva");
        botonVer.addActionListener(e -> verReserva());
        botonCancelar = new JButton("Cancelar reserva");
        botonCancelar.addActionListener(e -> cancelarORestaurar());
        JButton botonActualizar = new JButton("Actualizar");
        botonActualizar.addActionListener(e -> cargarDatos());

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarBoton();
            }
        });

        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.add(datos, BorderLayout.NORTH);
        centro.add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);

        JPanel botones = EstiloVentanas.crearBarraBotones();
        botones.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
        botones.add(botonVer);
        botones.add(botonCancelar);
        botones.add(botonActualizar);

        estadoCarga = new JLabel();
        JPanel inferior = new JPanel(new BorderLayout(0, 8));
        inferior.add(estadoCarga, BorderLayout.NORTH);
        inferior.add(botones, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);

        actualizarBoton();
        cargarDatos();
    }

    private void cargarDatos() {
        ConexionBD conexionBD = new ConexionBD();
        try {
            conexionBD.initBD(RUTA_BD);
            conexionBD.crearTablas();
            HabitacionesDAO habDAO = new HabitacionesDAO(conexionBD.getConnection());
            ReservaDAO reservaDAO = new ReservaDAO(conexionBD.getConnection());
            List<Habitacion> habitaciones = habDAO.obtenerHabitaciones();
            List<Reserva> nuevasReservas = reservaDAO.obtenerReservas();

            actualizarIndicadores(habitaciones, nuevasReservas);
            reservas = nuevasReservas;
            modelo.setRowCount(0);
            for (Reserva r : reservas) {
                modelo.addRow(new Object[] {r.getCodigo(), r.getCliente(),
                        r.getNumeroHabitacion(), r.getEstado()});
            }
            datosCargados = true;
            actualizarContador();
            actualizarBoton();
            estadoCarga.setText("Reservas cargadas desde SQLite: " + reservas.size());
        } catch (ClassNotFoundException | SQLException | DateTimeParseException e) {
            datosCargados = false;
            actualizarBoton();
            estadoCarga.setText("Error al actualizar. Los datos no se han confirmado.");
            JOptionPane.showMessageDialog(this, "No se pudo cargar el resumen: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            try {
                conexionBD.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void actualizarIndicadores(List<Habitacion> habitaciones, List<Reserva> datosReservas) {
        int disponibles = 0;
        int ocupadas = 0;
        LocalDate hoy = LocalDate.now();

        for (Habitacion h : habitaciones) {
            if (!h.isDisponible()) {
                continue;
            }
            disponibles++;
            for (Reserva r : datosReservas) {
                if (r.getNumeroHabitacion() == h.getNumero() && !r.isCancelada()) {
                    if (r.getFechaEntrada() == null || r.getFechaSalida() == null) {
                        throw new DateTimeParseException("La reserva " + r.getCodigo() + " no tiene fechas.", "", 0);
                    }
                    LocalDate entrada = LocalDate.parse(r.getFechaEntrada());
                    LocalDate salida = LocalDate.parse(r.getFechaSalida());
                    if (!entrada.isBefore(salida)) {
                        throw new DateTimeParseException("La salida debe ser posterior a la entrada: "
                                + r.getCodigo(), r.getFechaSalida(), 0);
                    }
                    if (!hoy.isBefore(entrada) && hoy.isBefore(salida)) {
                        ocupadas++;
                        break;
                    }
                }
            }
        }

        double porcentaje = 0;
        if (disponibles > 0) {
            porcentaje = ocupadas * 100.0 / disponibles;
        }
        habitacionesOcupadas.setText("Reservadas hoy: " + ocupadas + "/" + disponibles);
        ocupacion.setText(String.format("Ocupación: %.1f %%", porcentaje));
    }

    private Reserva getReservaSeleccionada() {
        int fila = tabla.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona una reserva");
            return null;
        }
        String codigo = (String) tabla.getValueAt(fila, COL_RESERVA);
        for (Reserva r : reservas) {
            if (codigo != null && codigo.equals(r.getCodigo())) {
                return r;
            }
        }
        return null;
    }

    private void verReserva() {
        Reserva r = getReservaSeleccionada();
        if (r == null) {
            return;
        }
        JOptionPane.showMessageDialog(this,
                "Reserva: " + r.getCodigo() + "\nCliente: " + r.getCliente()
                + "\nHabitación: " + r.getNumeroHabitacion()
                + "\nEntrada: " + r.getFechaEntrada() + "\nSalida: " + r.getFechaSalida()
                + "\nEstado: " + r.getEstado());
    }

    private void cancelarORestaurar() {
        Reserva r = getReservaSeleccionada();
        if (r == null) {
            return;
        }
        String nuevoEstado = CANCELACION;
        if (r.isCancelada()) {
            nuevoEstado = estadoAnterior.get(r.getCodigo());
            if (nuevoEstado == null) {
                nuevoEstado = ESTADO_POR_DEFECTO;
            }
        }

        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Cambiar la reserva " + r.getCodigo() + " a " + nuevoEstado + "?",
                "Confirmación", JOptionPane.YES_NO_OPTION);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        ConexionBD conexionBD = new ConexionBD();
        try {
            conexionBD.initBD(RUTA_BD);
            ReservaDAO reservaDAO = new ReservaDAO(conexionBD.getConnection());
            if (reservaDAO.cambiarEstadoReserva(r.getCodigo(), nuevoEstado)) {
                if (r.isCancelada()) {
                    estadoAnterior.remove(r.getCodigo());
                } else {
                    estadoAnterior.put(r.getCodigo(), r.getEstado());
                }
                cargarDatos();
            } else {
                JOptionPane.showMessageDialog(this, "La reserva ya no existe. Actualiza la tabla.");
                cargarDatos();
            }
        } catch (ClassNotFoundException | SQLException e) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el cambio: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            try {
                conexionBD.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void actualizarBoton() {
        int fila = tabla.getSelectedRow();
        boolean seleccionada = datosCargados && fila != -1;
        boolean cancelada = seleccionada
                && CANCELACION.equals(tabla.getValueAt(fila, COL_ESTADO));
        botonVer.setEnabled(seleccionada);
        botonCancelar.setEnabled(seleccionada);
        botonCancelar.setText(cancelada ? "Restaurar reserva" : "Cancelar reserva");
    }

    private void actualizarContador() {
        int activas = contarActivasR(0);
        contador.setText("No canceladas: " + activas);
    }

    private int contarActivasR(int fila) {
        if (fila >= tabla.getRowCount()) {
            return 0;
        }
        int estaFila = 0;
        if (!CANCELACION.equals(tabla.getValueAt(fila, COL_ESTADO))) {
            estaFila = 1;
        }
        return estaFila + contarActivasR(fila + 1);
    }
}
