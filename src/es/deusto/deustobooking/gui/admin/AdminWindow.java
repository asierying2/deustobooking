package es.deusto.deustobooking.gui.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.*;

import es.deusto.deustobooking.gui.loginui.LoginWindow;

public class AdminWindow  extends JFrame{

	private static final long serialVersionUID = 1L;
	
	public AdminWindow() {
		setTitle("DeustoBooking - Administrador");
		setSize(640, 480);
		setLocationRelativeTo(null);
		setDefaultCloseOperation(EXIT_ON_CLOSE);

		crearPaneles();
	}
	
	public static void main(String[] args) {
		
		SwingUtilities.invokeLater(() -> {
            AdminWindow ventana = new AdminWindow();
            ventana.setVisible(true);
        });
		
	}

	private void crearPaneles() {
		JTabbedPane pestanas = new JTabbedPane();

		pestanas.addTab("Resumen", new ResumenAdminPanel());
		pestanas.addTab("Habitaciones", new GestionHabitacionesPanel());
		pestanas.addTab("Reservas", new GestionReservasPanel());
		pestanas.addTab("Ocupación", new OcupacionPanel());

		add(pestanas, BorderLayout.CENTER);

//		cardLayout.show(panelCentral, "Resumen");
		JButton botonCerrarSesion = new JButton("Cerrar sesión");
		botonCerrarSesion.addActionListener(e -> {
			int r = JOptionPane.showConfirmDialog(this, "¿Cerrar sesión?",
					"Confirmar", JOptionPane.YES_NO_OPTION);
			if (r == JOptionPane.YES_OPTION) {
				new LoginWindow().setVisible(true);
				dispose();
			}
		});

		JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
		barra.setOpaque(false);
		barra.add(botonCerrarSesion);
		barra.setMaximumSize(barra.getPreferredSize());

		barra.setAlignmentX(1.0f);
		barra.setAlignmentY(0.0f);
		pestanas.setAlignmentX(1.0f);
		pestanas.setAlignmentY(0.0f);

		// To align the button and the tabs aesthetically, the AI suggested using OverlayLayout
		// that stacks the paint of the components
		JPanel contenedor = new JPanel() {
			@Override
			// This function tells Swing the children overlap, repaints both correctly
			public boolean isOptimizedDrawingEnabled() {
				return false;
			}
		};
		contenedor.setLayout(new OverlayLayout(contenedor));
		contenedor.add(barra);
		contenedor.add(pestanas);

		add(contenedor, BorderLayout.CENTER);
	}
}
