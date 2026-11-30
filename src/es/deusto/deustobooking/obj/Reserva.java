package es.deusto.deustobooking.obj;

public class Reserva {

    private String codigo;
    private String cliente;
    private int numeroHabitacion;
    private String fechaEntrada;
    private String fechaSalida;
    // Posibles estados: "Pendiente", "Confirmada", "Cancelada"
    private String estado;

    public Reserva(String codigo, String cliente, int numeroHabitacion,
            String fechaEntrada, String fechaSalida, String estado) {
        this.codigo = codigo;
        this.cliente = cliente;
        this.numeroHabitacion = numeroHabitacion;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.estado = estado;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getCliente() {
        return cliente;
    }

    public int getNumeroHabitacion() {
        return numeroHabitacion;
    }

    public String getFechaEntrada() {
        return fechaEntrada;
    }

    public String getFechaSalida() {
        return fechaSalida;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    // Atajo para no repetir la comparación de texto
    public boolean isCancelada() {
        return "Cancelada".equals(estado);
    }
}
