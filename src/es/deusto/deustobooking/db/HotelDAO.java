package es.deusto.deustobooking.db;

import es.deusto.deustobooking.obj.Hotel;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class HotelDAO {
    private final Connection conn;

    public HotelDAO(Connection conn) { this.conn = conn; }

    public int anadirHotel(Hotel h) throws SQLException {
        String sqlStatement = "INSERT INTO Hotel (nombre, direccion, ciudad, estado_prov, pais) VALUES (?, ?, ?, ?, ?)";
        // Statement.RETURN_GENERATED_KEYS -> requests generated id
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, h.getHotelName());
            stmt.setString(2, h.getHotelAddress());
            stmt.setString(3, h.getHotelCity());
            stmt.setString(4, h.getHotelState());
            stmt.setString(5, h.getHotelCountry());

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se encontró el ID");
    }

    public List<Hotel> obtenerHoteles() throws SQLException {
        String sqlStatement =  "SELECT * FROM Hotel";
        List<Hotel> hotelsResult = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                hotelsResult.add(crearHotel(rs));
            }
        }
        return hotelsResult;
    }

    public Hotel obtenerHotelPorID(int id) throws SQLException {
        String sqlStatement = "SELECT * FROM Hotel WHERE id=?";
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return crearHotel(rs);
                }
            }
        }
        return null;
    }

    // Search query by CITY or COUNTRY
    public List<Hotel> buscarHotelPorUbicacion(String ubicacion) throws SQLException {
        List<Hotel> hotelsResult = new ArrayList<>();
        String sqlStatement = "SELECT * FROM Hotel WHERE ciudad LIKE ? OR pais LIKE ?";
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement)) {
            String patron = "%" + ubicacion + "%";
            stmt.setString(1, patron);
            stmt.setString(2, patron);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    hotelsResult.add(crearHotel(rs));
                }
            }
        }
        return hotelsResult;
    }

    public List<Hotel> buscarHotelPorPrecio(double min, double max) throws SQLException {
        List<Hotel> hotelsResult = new ArrayList<>();
        String sqlStatement = """
                              SELECT DISTINCT h.* 
                              FROM Hotel h 
                              JOIN Habitacion hab ON hab.idHotel = h.id
                              WHERE hab.precioNoche BETWEEN ? AND ?
                              AND hab.disponible = 1
                              """;
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement)) {
            stmt.setDouble(1, min);
            stmt.setDouble(2, max);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    hotelsResult.add(crearHotel(rs));
                }
            }
        }
        return hotelsResult;
    }

    public List<Hotel> buscarHotelesDisponiblesPorFecha(LocalDate entrada, LocalDate salida) throws SQLException {
        List<Hotel> hotelsResult = new ArrayList<>();
        String sqlStatement = """
                SELECT DISTINCT h.*
                FROM Hotel h
                JOIN Habitacion hab ON hab.idHotel = h.id
                WHERE hab.disponible = 1
                AND NOT EXISTS (
                   SELECT 1 FROM Reserva r
                   WHERE r.numeroHabitacion = hab.numero
                   AND r.estado <> 'Cancelada'
                   AND r.fechaEntrada < ?
                   AND r.fechaSalida  > ?
                   )
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement)) {
            stmt.setString(1, salida.toString());
            stmt.setString(2, entrada.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    hotelsResult.add(crearHotel(rs));
                }
            }
        }
        return hotelsResult;
    }

    public boolean modificarHotel(Hotel hotel) throws SQLException {
        String sqlStatement = """
                UPDATE Hotel
                SET nombre = ?, direccion = ?, ciudad = ?, estado_prov = ?, pais = ?
                WHERE id = ?
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement)) {
            stmt.setString(1, hotel.getHotelName());
            stmt.setString(2, hotel.getHotelAddress());
            stmt.setString(3, hotel.getHotelCity());
            stmt.setString(4, hotel.getHotelState());
            stmt.setString(5, hotel.getHotelCountry());
            stmt.setInt(6, hotel.getId());

            return stmt.executeUpdate() > 0;
        }
    }

    // Fails with "FOREIGN KEY constraint failed" if the hotel still has rooms
    public boolean borrarHotel(int id) throws SQLException {
        String sqlStatement = "DELETE FROM Hotel WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sqlStatement)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    // Builds a Hotel from the current row of the ResultSet (avoids repeating this code)
    private Hotel crearHotel(ResultSet rs) throws SQLException {
        Hotel hotel = new Hotel(rs.getString("nombre"),
                rs.getString("direccion"),
                rs.getString("ciudad"),
                rs.getString("estado_prov"),
                rs.getString("pais"));
        hotel.setId(rs.getInt("id"));
        return hotel;
    }
}
