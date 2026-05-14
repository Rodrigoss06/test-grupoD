package true_proyect;

public class Main {
    public static void main(String[] args) {

    	ConexionSQLite.inicializarBD();
        ConexionSQLite.insertarUsuariosIniciales();
        new BibliotecaView();
    }
}
