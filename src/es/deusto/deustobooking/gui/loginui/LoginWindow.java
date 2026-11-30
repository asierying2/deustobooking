package es.deusto.deustobooking.gui.loginui;

import es.deusto.deustobooking.gui.EstiloVentanas;
import es.deusto.deustobooking.gui.MainWindow;
import es.deusto.deustobooking.gui.admin.AdminWindow;
import es.deusto.deustobooking.obj.TipoUsuario;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.Serial;

public class LoginWindow extends JFrame {
    @Serial
    private static final long serialVersionUID = 1L;

    // Datos del administrador (importante, solo se podrá acceder con estos datos a la pestaña de admin)
    private static final String ADMIN_CORREO = "admin@gmail.com";
    private static final String ADMIN_CONTRASENA = "admin";

    
    public LoginWindow() {
        this(TipoUsuario.USUARIO);
    }

    public LoginWindow(TipoUsuario tipo) {

        String titulo = "Iniciar sesión";
        if (tipo == TipoUsuario.ADMIN_HOTEL) {
            titulo = "Iniciar sesión (Administrador)";
        }

        JPanel contenido = EstiloVentanas.prepararVentana(this, titulo);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel loginPanel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        JPanel buttonPanel = EstiloVentanas.crearBarraBotones();

        JLabel nameField = new JLabel("Correo electrónico: ");
        JTextField nameEmail = new JTextField(26);

        JLabel passwordLabel = new JLabel("Contraseña: ");
        JPasswordField password = new JPasswordField(26);

        JButton loginButton = new JButton("Iniciar sesión");
        JButton registerButton = new JButton("Registrar...");
        JButton cancelButton = new JButton("Cancelar");

        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        loginPanel.add(nameField, c);

        c.gridx = 1;
        c.gridy = 0;
        loginPanel.add(nameEmail, c);

        c.gridx = 0;
        c.gridy = 1;
        loginPanel.add(passwordLabel, c);

        c.gridx = 1;
        c.gridy = 1;
        loginPanel.add(password, c);

        loginButton.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {

                String correo = nameEmail.getText().trim();
                String contrasena = new String(password.getPassword());

                if (tipo == TipoUsuario.ADMIN_HOTEL) {

                    
                    if (correo.equals(ADMIN_CORREO) && contrasena.equals(ADMIN_CONTRASENA)) {
                        dispose();
                        new AdminWindow().setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(LoginWindow.this, "Correo o contraseña incorrectos", "Error", JOptionPane.ERROR_MESSAGE);
                        password.setText("");
                    }

                }
            }
        });

        registerButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                new RegisterWindow();
                dispose();
            }
        });

        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
                new MainWindow();
            }
        });

        buttonPanel.add(loginButton);

        
        if (tipo == TipoUsuario.USUARIO) {
            buttonPanel.add(registerButton);
        }

        buttonPanel.add(cancelButton);

        contenido.add(loginPanel, BorderLayout.CENTER);
        contenido.add(buttonPanel, BorderLayout.SOUTH);

        setVisible(true);
    }

    public static void main(String[] args) {
        new LoginWindow();
    }
}