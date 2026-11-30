package es.deusto.deustobooking.gui.admin;

import es.deusto.deustobooking.gui.EstiloVentanas;
import es.deusto.deustobooking.obj.Reserva;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class GestionReservasPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private JTextField fechaDesde;
    private JTextField fechaHasta;
    private JComboBox<String> comboEstado;
    private DefaultTableModel modelo;

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);
    
 // Datos de ejemplo
    private Reserva[] reservas = {
        new Reserva("DB-1042", "Ana García", 101,
                "15/10/2026", "18/10/2026", false),

        new Reserva("DB-1043", "Iker Pérez", 201,
                "16/10/2026", "19/10/2026", false),

        new Reserva("DB-1044", "Leire Ruiz", 102,
                "17/10/2026", "20/10/2026", true)
    };

    public GestionReservasPanel() {

        setLayout(new BorderLayout(0, 8));

        JPanel superior = new JPanel(new BorderLayout(0, 8));

        JLabel titulo = new JLabel("Gestión de reservas recibidas");

        superior.add(titulo, BorderLayout.NORTH);
        superior.add(crearFiltros(), BorderLayout.SOUTH);

        add(superior, BorderLayout.NORTH);

        crearTabla();
        crearBotones();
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

        JTable tabla = new JTable(modelo);

        EstiloVentanas.prepararTabla(tabla);

        tabla.setDefaultEditor(Object.class, null);

        add(new JScrollPane(tabla), BorderLayout.CENTER);

        filtrarReservas();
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
	
	            LocalDate entrada = LocalDate.parse(
	                    r.getFechaEntrada(), FORMATO_FECHA);
	
	            LocalDate salida = LocalDate.parse(
	                    r.getFechaSalida(), FORMATO_FECHA);
	
	            String estado =
	                    r.isCancelada() ? "Cancelada" : "Confirmada";
	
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
	                r.getFechaEntrada() + " - " + r.getFechaSalida(),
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

        JButton botonDetalle = new JButton("Ver detalle");
        JButton botonConfirmar = new JButton("Confirmar");
        JButton botonCancelar = new JButton("Cancelar");
        JButton botonActualizar = new JButton("Actualizar");

        botones.add(botonDetalle);
        botones.add(botonConfirmar);
        botones.add(botonCancelar);
        botones.add(botonActualizar);

        add(botones, BorderLayout.SOUTH);
    }
}