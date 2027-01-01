package es.deusto.deustobooking.db;

import es.deusto.deustobooking.obj.Habitacion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HabitacionesDAO {
    private final Connection con;

    public HabitacionesDAO(Connection con) {
        this.con = con;
    }

    public void insertarHabitacion(Habitacion h) throws SQLException {
        if (h.getIdHotel() <= 0) {
            throw new SQLException("Selecciona un hotel antes de guardar la habitación.");
        }

        String sql = "INSERT INTO Habitacion (numero, idHotel, tipo, capacidad, precioNoche, disponible) VALUES (?, ?, ?, ?, ?, ?);";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, h.getNumero());
            ps.setInt(2, h.getIdHotel());
            ps.setString(3, h.getTipo());
            ps.setInt(4, h.getCapacidad());
            ps.setDouble(5, h.getPrecioNoche());
            ps.setBoolean(6, h.isDisponible());

            ps.executeUpdate();
        }
    }

    public List<Habitacion> obtenerHabitaciones() throws SQLException {

        List<Habitacion> habitaciones = new ArrayList<Habitacion>();

        String sql = "SELECT * FROM Habitacion ORDER BY numero;";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                int numero = rs.getInt("numero");
                int idHotel = rs.getInt("idHotel");
                String tipo = rs.getString("tipo");
                int capacidad = rs.getInt("capacidad");
                double precio = rs.getDouble("precioNoche");
                boolean disponible = rs.getBoolean("disponible");

                Habitacion h = new Habitacion(numero, tipo, capacidad, precio, disponible);

                if (idHotel > 0) {
                    h.setIdHotel(idHotel);
                }
                habitaciones.add(h);
            }
        }

        return habitaciones;
    }
    public boolean modificarHabitacion(Habitacion h) throws SQLException {
        if (h.getIdHotel() <= 0) {
            throw new SQLException("Selecciona un hotel antes de modificar la habitación.");
        }

        String sql = "UPDATE Habitacion SET tipo = ?, capacidad = ?, precioNoche = ?, disponible = ?, idHotel = ? WHERE numero = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, h.getTipo());
            ps.setInt(2, h.getCapacidad());
            ps.setDouble(3, h.getPrecioNoche());
            ps.setBoolean(4, h.isDisponible());
            ps.setInt(5, h.getIdHotel());
            ps.setInt(6, h.getNumero());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean darDeBajaHabitacion(int numero) throws SQLException {
        String sql = "UPDATE Habitacion SET disponible = 0 WHERE numero = ? AND disponible = 1";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, numero);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean borrarHabitacion(int numero) throws SQLException {
        String sql = "DELETE FROM Habitacion WHERE numero = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, numero);

            return ps.executeUpdate() > 0;
        }
    }
}
