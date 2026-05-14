package true_proyect;

public class Usuario {
    private int id;
    private String nombre;
    private boolean activo;
    private boolean sancionado;

    public Usuario(int id, String nombre, boolean activo, boolean sancionado) {
        this.id = id;
        this.nombre = nombre;
        this.activo = activo;
        this.sancionado = sancionado;
    }

    public int getId() { return id; }
    public boolean isActivo() { return activo; }
    public boolean isSancionado() { return sancionado; }
}
