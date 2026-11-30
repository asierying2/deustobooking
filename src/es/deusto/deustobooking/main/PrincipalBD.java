package es.deusto.deustobooking.main;
import es.deusto.deustobooking.db.ReservaDAO;
import es.deusto.deustobooking.obj.Reserva;

import java.sql.SQLException;

import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;
import es.deusto.deustobooking.obj.Habitacion;

public class PrincipalBD {

    public static void main(String[] args) {

        ConexionBD conexionBd = new ConexionBD();

        try {

            conexionBd.initBD("resources/db/deustobooking.db");
            conexionBd.crearTablas();

            HabitacionesDAO habDAO = new HabitacionesDAO(conexionBd.getConnection());
            if (habDAO.obtenerHabitaciones().isEmpty()) {

                habDAO.insertarHabitacion(new Habitacion(101, "Doble estándar", 2, 120, true));
                habDAO.insertarHabitacion(new Habitacion(102, "Doble estándar", 2, 120, true));
                habDAO.insertarHabitacion(new Habitacion(201, "Doble superior", 2, 145, true));
                habDAO.insertarHabitacion(new Habitacion(301, "Suite", 3, 190, false));
            }

            System.out.println(habDAO.obtenerHabitaciones());

            ReservaDAO reservaDAO = new ReservaDAO(conexionBd.getConnection());
            conexionBd.getConnection().setAutoCommit(false);

            try {
                Reserva r = new Reserva("PRUEBA-01", "Cliente prueba",
                        101, "2026-12-10", "2026-12-12", "Pendiente");

                reservaDAO.anadirReserva(r);

                System.out.println("Reservas: " + reservaDAO.obtenerReservas().size());
                System.out.println("Confirmar: " + reservaDAO.cambiarEstadoReserva("PRUEBA-01", "Confirmada"));
                System.out.println("Cancelar: " + reservaDAO.cambiarEstadoReserva("PRUEBA-01", "Cancelada"));
                System.out.println("Borrar: " + reservaDAO.borrarReserva("PRUEBA-01"));
            } finally {
                conexionBd.getConnection().rollback();
                conexionBd.getConnection().setAutoCommit(true);
            }

        } catch (ClassNotFoundException | SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                conexionBd.closeBD();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
