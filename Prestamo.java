package true_proyect;


import java.time.LocalDate;

public class Prestamo {
    private static int contador = 1;

    private int id;
    private Usuario usuario;
    private Libro libro;
    private LocalDate fechaPrestamo;
    private LocalDate fechaDevolucionEstimada;
    private LocalDate fechaDevolucionReal;
    private String estado;

    public Prestamo(Usuario usuario, Libro libro,LocalDate fechaPrestamo,LocalDate fechaDevolucionEstimada) {

        this.id = contador++;
        this.usuario = usuario;
        this.libro = libro;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaDevolucionEstimada = fechaDevolucionEstimada;
        this.estado = "Activo";
    }

    public int getId() { return id; }
    public String getEstado() { return estado; }
    public Libro getLibro() { return libro; }

    public void devolver(LocalDate fechaReal) {
        this.fechaDevolucionReal = fechaReal;
        this.estado = "Devuelto";
    }
}


