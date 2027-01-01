package es.deusto.deustobooking;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import es.deusto.deustobooking.db.ConexionBD;
import es.deusto.deustobooking.db.HabitacionesDAO;
import es.deusto.deustobooking.db.HotelDAO;
import es.deusto.deustobooking.db.ReservaDAO;
import es.deusto.deustobooking.main.PrincipalBD;
import es.deusto.deustobooking.obj.Habitacion;
import es.deusto.deustobooking.obj.Hotel;
import es.deusto.deustobooking.obj.Reserva;

//FUENTE-EXTERNA
//URL: ChatGPT
//ADAPTADO: comprobaciones de integración con ficheros temporales, sin modificar la BD del proyecto.
public class PruebasBD {

    private static int comprobaciones = 0;

    public static void main(String[] args) throws Exception {
        probarOperaciones();
        probarInicializacionInterrumpida();
        probarDatosExistentes();
        System.out.println("OK: " + comprobaciones + " comprobaciones de base de datos.");
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
        comprobaciones++;
        System.out.println("OK " + comprobaciones + ": " + mensaje);
    }

    private static void probarOperaciones() throws Exception {
        File fichero = File.createTempFile("deustobooking-prueba-", ".db");
        ConexionBD bd = new ConexionBD();
        try {
            bd.initBD(fichero.getAbsolutePath());
            bd.crearTablas();
            Connection con = bd.getConnection();
            try (PreparedStatement ps = con.prepareStatement("PRAGMA foreign_keys");
                    ResultSet rs = ps.executeQuery()) {
                comprobar(rs.next() && rs.getInt(1) == 1, "Claves externas activadas");
            }
            comprobar(PrincipalBD.inicializarDatos(bd), "Primera inicialización");
            comprobar(!PrincipalBD.inicializarDatos(bd), "No se repiten los datos de ejemplo");
            comprobar(con.getAutoCommit(), "Autocommit restaurado");

            HotelDAO hoteles = new HotelDAO(con);
            HabitacionesDAO habitaciones = new HabitacionesDAO(con);
            ReservaDAO reservas = new ReservaDAO(con);
            comprobar(hoteles.obtenerHoteles().size() == 1, "Un hotel persistente");
            comprobar(habitaciones.obtenerHabitaciones().size() == 4, "Cuatro habitaciones persistentes");
            comprobar(reservas.obtenerReservas().size() == 3, "Tres reservas persistentes");
            int idHotel = hoteles.obtenerHoteles().get(0).getId();
            for (Habitacion h : habitaciones.obtenerHabitaciones()) {
                comprobar(h.getIdHotel() == idHotel, "Hotel recuperado de habitación " + h.getNumero());
            }

            Habitacion prototipo = new Habitacion(800, "Doble", 2, 100, true);
            comprobar(prototipo.calcularImporte(2) == 200, "Constructor del prototipo conservado");
            boolean rechazado = false;
            try {
                habitaciones.insertarHabitacion(prototipo);
            } catch (SQLException e) {
                rechazado = true;
            }
            comprobar(rechazado, "No se guarda una habitación sin hotel");

            rechazado = false;
            try {
                habitaciones.insertarHabitacion(new Habitacion(801, 99999, "Doble", 2, 100, true));
            } catch (SQLException e) {
                rechazado = true;
            }
            comprobar(rechazado, "La clave externa impide guardar un hotel inexistente");

            int segundoHotel = hoteles.anadirHotel(new Hotel("Otro hotel", "Calle 2", "Bilbao", "Bizkaia", "España"));
            Habitacion primera = habitaciones.obtenerHabitaciones().get(0);
            primera.setIdHotel(segundoHotel);
            primera.setPrecioNoche(130);
            comprobar(habitaciones.modificarHabitacion(primera), "Modificar habitación");
            primera = habitaciones.obtenerHabitaciones().get(0);
            comprobar(primera.getIdHotel() == segundoHotel && primera.getPrecioNoche() == 130,
                    "Modificación de hotel y precio recuperada");
            comprobar(!habitaciones.modificarHabitacion(new Habitacion(9999, idHotel, "Doble", 2, 100, true)),
                    "Modificar habitación inexistente devuelve false");

            rechazado = false;
            try {
                habitaciones.borrarHabitacion(101);
            } catch (SQLException e) {
                rechazado = true;
            }
            comprobar(rechazado, "No se borra una habitación con reservas");
            habitaciones.insertarHabitacion(new Habitacion(900, idHotel, "Individual", 1, 60, true));
            comprobar(habitaciones.borrarHabitacion(900), "Borrar habitación sin reservas");
            comprobar(!habitaciones.borrarHabitacion(900), "Segundo borrado devuelve false");

            comprobar(reservas.cambiarEstadoReserva("DEMO-01", "Cancelada"), "Cancelar reserva");
            comprobar(reservas.obtenerReservas().get(0).isCancelada(), "Cancelación recuperada");
            comprobar(reservas.cambiarEstadoReserva("DEMO-01", "Confirmada"), "Restaurar estado");
            comprobar(!reservas.cambiarEstadoReserva("NO-EXISTE", "Cancelada"), "Reserva inexistente devuelve false");

            rechazado = false;
            try {
                reservas.cambiarEstadoReserva("DEMO-01", "Inventada");
            } catch (SQLException e) {
                rechazado = true;
            }
            comprobar(rechazado, "CHECK impide un estado no permitido");
            comprobar(!reservas.cambiarEstadoReserva("DEMO-01' OR '1'='1", "Cancelada"),
                    "El código se trata como dato, no como SQL");

            con.setAutoCommit(false);
            reservas.anadirReserva(new Reserva("PRUEBA-TEMP", "Cliente prueba", 101,
                    "2027-01-10", "2027-01-12", "Pendiente"));
            reservas.cambiarEstadoReserva("DEMO-01", "Cancelada");
            rechazado = false;
            try {
                PrincipalBD.inicializarDatos(bd);
            } catch (SQLException e) {
                rechazado = true;
            }
            comprobar(rechazado && !con.getAutoCommit(), "Inicializar no confirma una transacción ajena");
            con.rollback();
            con.setAutoCommit(true);
            comprobar(reservas.obtenerReservas().size() == 3 && !reservas.obtenerReservas().get(0).isCancelada(),
                    "Rollback deshace inserción y cambio de estado");

            reservas.anadirReserva(new Reserva("BORRAR", "Cliente prueba", 101,
                    "2027-01-10", "2027-01-12", "Pendiente"));
            comprobar(reservas.borrarReserva("BORRAR"), "Borrar reserva");
            comprobar(!reservas.borrarReserva("BORRAR"), "Borrar reserva inexistente devuelve false");
            try (PreparedStatement ps = con.prepareStatement("PRAGMA foreign_key_check");
                    ResultSet rs = ps.executeQuery()) {
                comprobar(!rs.next(), "No hay referencias rotas");
            }

            bd.closeBD();
            bd.initBD(fichero.getAbsolutePath());
            List<Habitacion> leidas = new HabitacionesDAO(bd.getConnection()).obtenerHabitaciones();
            comprobar(leidas.size() == 4 && leidas.get(0).getPrecioNoche() == 130,
                    "Los cambios persisten al cerrar y abrir");
            comprobar(new ReservaDAO(bd.getConnection()).obtenerReservas().size() == 3,
                    "Las reservas persisten al cerrar y abrir");
        } finally {
            bd.closeBD();
            fichero.delete();
        }
    }

    private static void probarInicializacionInterrumpida() throws Exception {
        File fichero = File.createTempFile("deustobooking-fallo-", ".db");
        ConexionBD bd = new ConexionBD();
        try {
            bd.initBD(fichero.getAbsolutePath());
            String sql = "CREATE TABLE Reserva (codigo TEXT PRIMARY KEY CHECK(codigo <> 'DEMO-02'), "
                    + "cliente TEXT, numeroHabitacion INTEGER NOT NULL, fechaEntrada TEXT, fechaSalida TEXT, "
                    + "estado TEXT NOT NULL, FOREIGN KEY(numeroHabitacion) REFERENCES Habitacion(numero))";
            try (PreparedStatement ps = bd.getConnection().prepareStatement(sql)) {
                ps.execute();
            }
            bd.crearTablas();
            boolean fallo = false;
            try {
                PrincipalBD.inicializarDatos(bd);
            } catch (SQLException e) {
                fallo = true;
            }
            comprobar(fallo, "Se detecta un fallo durante la inicialización");
            comprobar(new HotelDAO(bd.getConnection()).obtenerHoteles().isEmpty(), "Rollback de hotel inicial");
            comprobar(new HabitacionesDAO(bd.getConnection()).obtenerHabitaciones().isEmpty(), "Rollback de habitaciones iniciales");
            comprobar(new ReservaDAO(bd.getConnection()).obtenerReservas().isEmpty(), "Rollback de reservas iniciales");
            comprobar(bd.getConnection().getAutoCommit(), "Autocommit restaurado tras el fallo");
        } finally {
            bd.closeBD();
            fichero.delete();
        }
    }

    private static void probarDatosExistentes() throws Exception {
        File fichero = File.createTempFile("deustobooking-existente-", ".db");
        ConexionBD bd = new ConexionBD();
        try {
            bd.initBD(fichero.getAbsolutePath());
            bd.crearTablas();
            HotelDAO hoteles = new HotelDAO(bd.getConnection());
            hoteles.anadirHotel(new Hotel("Hotel existente", "Calle", "Bilbao", "Bizkaia", "España"));
            comprobar(!PrincipalBD.inicializarDatos(bd), "No se añaden ejemplos a datos existentes");
            comprobar(hoteles.obtenerHoteles().size() == 1
                    && "Hotel existente".equals(hoteles.obtenerHoteles().get(0).getHotelName()),
                    "Los datos existentes se conservan");
        } finally {
            bd.closeBD();
            fichero.delete();
        }
    }
}
