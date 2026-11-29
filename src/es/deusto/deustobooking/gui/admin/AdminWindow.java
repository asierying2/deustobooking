package es.deusto.deustobooking.gui.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.CardLayout;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.JButton;
import es.deusto.deustobooking.gui.loginui.LoginWindow;

public class AdminWindow  extends JFrame{

	private static final long serialVersionUID = 1L;
	private CardLayout cardLayout;
	private JPanel panelCentral;
	
	public AdminWindow() {
		setTitle("DeustoBooking - Administrador");
		setSize(640, 480);
		setLocationRelativeTo(null);
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		
		crearMenu();
		crearPaneles();
		
	};
	
	public static void main(String[] args) {
		
		SwingUtilities.invokeLater(() -> {
            AdminWindow ventana = new AdminWindow();
            ventana.setVisible(true);
        });
		
	}
	
	private void crearPaneles() {

	    cardLayout = new CardLayout();
	    panelCentral = new JPanel(cardLayout);

	    panelCentral.add(new ResumenAdminPanel(), "Resumen");
	    panelCentral.add(new GestionHabitacionesPanel(), "Habitaciones");
	    panelCentral.add(new GestionReservasPanel(), "Reservas");
	    panelCentral.add(new OcupacionPanel(), "Ocupacion");

	    add(panelCentral, BorderLayout.CENTER);

	    cardLayout.show(panelCentral, "Resumen");
	}
	
	public void crearMenu() {
		
		JPanel menu = new JPanel();
		
		//poner botones a la izquierda
		menu.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 5));
		
		JButton botonResumen = new JButton("Resumen");
	    JButton botonHabitaciones = new JButton("Habitaciones");
	    JButton botonReservas = new JButton("Reservas");
	    JButton botonOcupacion = new JButton("Ocupación");
	    JButton botonCerrarSesion = new JButton("Cerrar sesión");
	    
	    botonResumen.addActionListener(e -> {
	        cardLayout.show(panelCentral, "Resumen");
	    });

	    botonHabitaciones.addActionListener(e -> {
	        cardLayout.show(panelCentral, "Habitaciones");
	    });

	    botonReservas.addActionListener(e -> {
	        cardLayout.show(panelCentral, "Reservas");
	    });

	    botonOcupacion.addActionListener(e -> {
	        cardLayout.show(panelCentral, "Ocupacion");
	    });
	    
	    botonCerrarSesion.addActionListener(e -> {
	        LoginWindow ventanaLogin = new LoginWindow();
	        ventanaLogin.setVisible(true);
	        dispose();
	    });
	    
	    menu.add(botonResumen);
	    menu.add(botonHabitaciones);
	    menu.add(botonReservas);
	    menu.add(botonOcupacion);
	    menu.add(botonCerrarSesion);
	    
	    add(menu, BorderLayout.NORTH);
	}
  
}
