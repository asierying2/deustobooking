package es.deusto.deustobooking.gui.admin;

import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;
import es.deusto.deustobooking.db.ReservaDAO;
import es.deusto.deustobooking.gui.EstiloVentanas;
import es.deusto.deustobooking.obj.Habitacion;
import es.deusto.deustobooking.obj.Reserva;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class GestionReservasPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String RUTA_BD = "resources/db/deustobooking.db";

    private JTextField fechaDesde;
    private JTextField fechaHasta;
    private JComboBox<String> comboEstado;
    private DefaultTableModel modelo;
    private JTable tabla;

    private JButton botonDetalle;
    private JButton botonConfirmar;
    private JButton botonCancelar;
    private JButton botonActualizar;
    private JProgressBar barraProgreso;

    // Formato que escribe el usuario en los filtros y que se ve en la tabla
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    // Reservas cargadas de la BD (se filtran en memoria, sin volver a la BD)
    private List<Reserva> reservas = new ArrayList<>();
    // Precio por noche de cada habitación, para calcular el total en el detalle
    private Map<Integer, Double> precios = new HashMap<>();

    public GestionReservasPanel() {

        setLayout(new BorderLayout(0, 8));

        JPanel superior = new JPanel(new BorderLayout(0, 8));

        JLabel titulo = new JLabel("Gestión de reservas recibidas");

        superior.add(titulo, BorderLayout.NORTH);
        superior.add(crearFiltros(), BorderLayout.SOUTH);

        add(superior, BorderLayout.NORTH);

        crearTabla();
        crearBotones();

        cargarReservas();
    }

    private JPanel crearFiltros() {

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JLabel labelDesde = new JLabel("Desde:");
        fechaDesde = new JTextField("15/10/2026", 8);

        JLabel labelHasta = new JLabel("Hasta:");
        fechaHasta = new JTextField("31/10/2026", 8);

        comboEstado = new JComboBox<>(new String[] {
            "Todos",
            "Confirmada",
            "Pendiente",
            "Cancelada"
        });

        filtros.add(labelDesde);
        filtros.add(fechaDesde);
        filtros.add(labelHasta);
        filtros.add(fechaHasta);
        filtros.add(comboEstado);

        comboEstado.addActionListener(e -> {
            filtrarReservas();
        });

        DocumentListener listenerFechas = new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrarReservas();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrarReservas();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrarReservas();
            }
        };

        fechaDesde.getDocument().addDocumentListener(listenerFechas);
        fechaHasta.getDocument().addDocumentListener(listenerFechas);

        return filtros;
    }

    private void crearTabla() {

        String[] columnas = {
            "Reserva", "Cliente", "Hab.", "Fechas", "Estado"
        };

        modelo = new DefaultTableModel(columnas, 0);

        tabla = new JTable(modelo);

        EstiloVentanas.prepararTabla(tabla);

        tabla.setDefaultEditor(Object.class, null);

        add(new JScrollPane(tabla), BorderLayout.CENTER);
        }

	private void filtrarReservas() {

		if (fechaDesde.getText().length() != 10
		        || fechaHasta.getText().length() != 10) {
		    return;
		}

	    try {

	        LocalDate desde = LocalDate.parse(
	                fechaDesde.getText(), FORMATO_FECHA);

	        LocalDate hasta = LocalDate.parse(
	                fechaHasta.getText(), FORMATO_FECHA);

	        if (desde.isAfter(hasta)) {
	            return;
	        }

	        String estadoSeleccionado =
	                (String) comboEstado.getSelectedItem();

	        modelo.setRowCount(0);

	        for (Reserva r : reservas) {

	            // En la BD las fechas se guardan como yyyy-MM-dd
	            LocalDate entrada;
	            LocalDate salida;
	            try {
	                entrada = LocalDate.parse(r.getFechaEntrada());
	                salida = LocalDate.parse(r.getFechaSalida());
	            } catch (DateTimeParseException ex) {
	                continue; // reserva con fecha mal guardada: no se muestra
	            }

	            String estado = r.getEstado();

	            if (!salida.isAfter(desde) || entrada.isAfter(hasta)) {
	                continue;
	            }

	            if (!estadoSeleccionado.equals("Todos")
	                    && !estado.equals(estadoSeleccionado)) {
	                continue;
	            }

	            Object[] fila = {
	                r.getCodigo(),
	                r.getCliente(),
	                r.getNumeroHabitacion(),
	                entrada.format(FORMATO_FECHA) + " - " + salida.format(FORMATO_FECHA),
	                estado
	            };

	            modelo.addRow(fila);
	        }

	    } catch (DateTimeParseException e) {

	        JOptionPane.showMessageDialog(this,
	                "Introduce fechas válidas con el formato dd/MM/aaaa.",
	                "Fechas incorrectas",
	                JOptionPane.ERROR_MESSAGE);
	    }
	}

    private void crearBotones() {

        JPanel botones = EstiloVentanas.crearBarraBotones();

        botonDetalle = new JButton("Ver detalle...");
        botonConfirmar = new JButton("Confirmar");
        botonCancelar = new JButton("Cancelar...");
        botonActualizar = new JButton("Actualizar");

        botonDetalle.addActionListener(e -> {
            verDetalle();
        });

        botonConfirmar.addActionListener(e -> {
            cambiarEstado("Confirmada");
        });

        botonCancelar.addActionListener(e -> {
            cambiarEstado("Cancelada");
        });

        botonActualizar.addActionListener(e -> {
            cargarReservas();
        });

        botones.add(botonDetalle);
        botones.add(botonConfirmar);
        botones.add(botonCancelar);
        botones.add(botonActualizar);

        barraProgreso = new JProgressBar();
        barraProgreso.setStringPainted(true);
        barraProgreso.setString("Listo");

        // Botones arriba y barra de progreso debajo, como en el boceto
        JPanel inferior = new JPanel(new BorderLayout(0, 8));
        inferior.add(botones, BorderLayout.NORTH);
        inferior.add(barraProgreso, BorderLayout.SOUTH);

        add(inferior, BorderLayout.SOUTH);
    }

    // Carga las reservas y los precios de las habitaciones desde la BD en otro hilo
    private void cargarReservas() {

        empezarTarea("Cargando reservas...");

        SwingWorker<List<Reserva>, Void> worker = new SwingWorker<>() {

            private Map<Integer, Double> preciosCargados = new HashMap<>();

            @Override
            protected List<Reserva> doInBackground() throws Exception {
                ConexionBD conexionBD = new ConexionBD();
                try {
                    conexionBD.initBD(RUTA_BD);

                    HabitacionesDAO habDAO = new HabitacionesDAO(conexionBD.getConnection());
                    for (Habitacion h : habDAO.obtenerHabitaciones()) {
                        preciosCargados.put(h.getNumero(), h.getPrecioNoche());
                    }

                    ReservaDAO resDAO = new ReservaDAO(conexionBD.getConnection());
                    return resDAO.obtenerReservas();
                } finally {
                    conexionBD.closeBD();
                }
            }

            @Override
            protected void done() {
                try {
                    reservas = get();
                    precios = preciosCargados;
                    filtrarReservas();
                    terminarTarea("Reservas cargadas: " + reservas.size());
                } catch (Exception e) {
                    terminarTarea("Error al cargar");
                    JOptionPane.showMessageDialog(GestionReservasPanel.this,
                            "Error al cargar las reservas: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
    }

    // Devuelve la reserva de la fila seleccionada, o null si no hay ninguna
    private Reserva getReservaSeleccionada() {

        int fila = tabla.getSelectedRow();

        if (fila == -1) {
            JOptionPane.showMessageDialog(this,
                    "Selecciona una reserva de la tabla.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }

        String codigo = (String) modelo.getValueAt(fila, 0);

        for (Reserva r : reservas) {
            if (r.getCodigo().equals(codigo)) {
                return r;
            }
        }
        return null;
    }

    private void verDetalle() {

        Reserva r = getReservaSeleccionada();
        if (r == null) {
            return;
        }

        LocalDate entrada = LocalDate.parse(r.getFechaEntrada());
        LocalDate salida = LocalDate.parse(r.getFechaSalida());
        long noches = ChronoUnit.DAYS.between(entrada, salida);

        Double precioNoche = precios.get(r.getNumeroHabitacion());
        String total = (precioNoche == null)
                ? "desconocido"
                : String.format("%.2f €", precioNoche * noches);

        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this),
                "Detalle de " + r.getCodigo());
        dialogo.setModal(true);

        JPanel datos = new JPanel(new GridLayout(0, 2, 10, 6));
        datos.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        datos.add(new JLabel("Cliente:"));
        datos.add(new JLabel(r.getCliente()));
        datos.add(new JLabel("Habitación:"));
        datos.add(new JLabel(String.valueOf(r.getNumeroHabitacion())));
        datos.add(new JLabel("Entrada:"));
        datos.add(new JLabel(entrada.format(FORMATO_FECHA)));
        datos.add(new JLabel("Salida:"));
        datos.add(new JLabel(salida.format(FORMATO_FECHA)));
        datos.add(new JLabel("Noches:"));
        datos.add(new JLabel(String.valueOf(noches)));
        datos.add(new JLabel("Total:"));
        datos.add(new JLabel(total));
        datos.add(new JLabel("Estado:"));
        datos.add(new JLabel(r.getEstado()));

        JButton botonCerrar = new JButton("Cerrar");
        botonCerrar.addActionListener(e -> {
            dialogo.dispose();
        });

        JPanel botones = EstiloVentanas.crearBarraBotones();
        botones.add(botonCerrar);

        dialogo.add(datos, BorderLayout.CENTER);
        dialogo.add(botones, BorderLayout.SOUTH);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    // Pide confirmación, guarda el nuevo estado en la BD en otro hilo y refresca la tabla
    private void cambiarEstado(String nuevoEstado) {

        Reserva r = getReservaSeleccionada();
        if (r == null) {
            return;
        }

        if (r.getEstado().equals(nuevoEstado)) {
            JOptionPane.showMessageDialog(this,
                    "La reserva " + r.getCodigo() + " ya está " + nuevoEstado.toLowerCase() + ".",
                    "Aviso",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String accion = nuevoEstado.equals("Cancelada") ? "cancelar" : "confirmar";

        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Seguro que quieres " + accion + " la reserva " + r.getCodigo()
                        + " de " + r.getCliente() + "?",
                "Confirmar cambio",
                JOptionPane.YES_NO_OPTION);

        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        String codigo = r.getCodigo();
        empezarTarea("Guardando cambios...");

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {

            @Override
            protected Boolean doInBackground() throws Exception {
                ConexionBD conexionBD = new ConexionBD();
                try {
                    conexionBD.initBD(RUTA_BD);
                    ReservaDAO resDAO = new ReservaDAO(conexionBD.getConnection());
                    return resDAO.cambiarEstadoReserva(codigo, nuevoEstado);
                } finally {
                    conexionBD.closeBD();
                }
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        terminarTarea("Reserva " + codigo + " " + nuevoEstado.toLowerCase());
                        cargarReservas(); // refrescar la tabla con los datos de la BD
                    } else {
                        terminarTarea("No se encontró la reserva");
                        JOptionPane.showMessageDialog(GestionReservasPanel.this,
                                "No se encontró la reserva " + codigo + " en la base de datos.",
                                "Aviso",
                                JOptionPane.WARNING_MESSAGE);
                    }
                } catch (Exception e) {
                    terminarTarea("Error al guardar");
                    JOptionPane.showMessageDialog(GestionReservasPanel.this,
                            "Error al guardar el cambio: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
    }

    // Mientras se trabaja con la BD: barra en movimiento y botones desactivados
    private void empezarTarea(String mensaje) {
        barraProgreso.setIndeterminate(true);
        barraProgreso.setString(mensaje);
        activarBotones(false);
    }

    private void terminarTarea(String mensaje) {
        barraProgreso.setIndeterminate(false);
        barraProgreso.setString(mensaje);
        activarBotones(true);
    }

    private void activarBotones(boolean activos) {
        botonDetalle.setEnabled(activos);
        botonConfirmar.setEnabled(activos);
        botonCancelar.setEnabled(activos);
        botonActualizar.setEnabled(activos);
    }
}
