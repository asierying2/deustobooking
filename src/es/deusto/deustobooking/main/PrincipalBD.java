package es.deusto.deustobooking.main;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;
import es.deusto.deustobooking.db.HotelDAO;
import es.deusto.deustobooking.db.ReservaDAO;
import es.deusto.deustobooking.obj.Habitacion;
import es.deusto.deustobooking.obj.Hotel;
import es.deusto.deustobooking.obj.Reserva;

//FUENTE-EXTERNA
//URL: ChatGPT
//ADAPTADO: inicialización persistente y transaccional solo cuando las tablas están vacías.
public class PrincipalBD {

    public static void main(String[] args) {
        String ruta = "resources/db/deustobooking.db";
        if (args.length > 0) {
            ruta = args[0];
        }

        ConexionBD conexionBd = new ConexionBD();
        try {
            conexionBd.initBD(ruta);
            conexionBd.crearTablas();

            if (inicializarDatos(conexionBd)) {
                System.out.println("Datos de ejemplo guardados: 1 hotel, 4 habitaciones y 3 reservas.");
            } else {
                System.out.println("La base de datos ya contiene información. No se han añadido ejemplos.");
            }

            HabitacionesDAO habDAO = new HabitacionesDAO(conexionBd.getConnection());
            ReservaDAO reservaDAO = new ReservaDAO(conexionBd.getConnection());
            System.out.println("Habitaciones: " + habDAO.obtenerHabitaciones().size());
            System.out.println("Reservas: " + reservaDAO.obtenerReservas().size());
        } catch (ClassNotFoundException | SQLException e) {
            System.err.println("No se ha podido inicializar la base de datos: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                conexionBd.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public static boolean inicializarDatos(ConexionBD conexionBd) throws SQLException {
        Connection con = conexionBd.getConnection();
        if (!con.getAutoCommit()) {
            throw new SQLException("Termina la transacción actual antes de inicializar los datos.");
        }

        HotelDAO hotelDAO = new HotelDAO(con);
        HabitacionesDAO habDAO = new HabitacionesDAO(con);
        ReservaDAO reservaDAO = new ReservaDAO(con);

        con.setAutoCommit(false);
        try {
            if (!hotelDAO.obtenerHoteles().isEmpty()
                    || !habDAO.obtenerHabitaciones().isEmpty()
                    || !reservaDAO.obtenerReservas().isEmpty()) {
                con.rollback();
                return false;
            }

            Hotel hotel = new Hotel("Hotel de ejemplo", "Dirección de ejemplo",
                    "Bilbao", "Bizkaia", "España");
            int idHotel = hotelDAO.anadirHotel(hotel);

            habDAO.insertarHabitacion(new Habitacion(101, idHotel, "Doble estándar", 2, 120, true));
            habDAO.insertarHabitacion(new Habitacion(102, idHotel, "Doble estándar", 2, 120, true));
            habDAO.insertarHabitacion(new Habitacion(201, idHotel, "Doble superior", 2, 145, true));
            habDAO.insertarHabitacion(new Habitacion(301, idHotel, "Suite", 3, 190, false));

            LocalDate hoy = LocalDate.now();
            reservaDAO.anadirReserva(new Reserva("DEMO-01", "Cliente de ejemplo 1", 101,
                    hoy.minusDays(1).toString(), hoy.plusDays(2).toString(), "Confirmada"));
            reservaDAO.anadirReserva(new Reserva("DEMO-02", "Cliente de ejemplo 2", 102,
                    hoy.plusDays(1).toString(), hoy.plusDays(3).toString(), "Pendiente"));
            reservaDAO.anadirReserva(new Reserva("DEMO-03", "Cliente de ejemplo 3", 201,
                    hoy.toString(), hoy.plusDays(2).toString(), "Cancelada"));

            con.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }
}
