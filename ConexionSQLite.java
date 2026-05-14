package true_proyect;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class ConexionSQLite {

    private static final String URL = "jdbc:sqlite:biblioteca.db?busy_timeout=5000";

    public static Connection conectar() {
        try {
            return DriverManager.getConnection(URL);
        } catch (SQLException e) {
            System.out.println("❌ Error al conectar con SQLite: " + e.getMessage());
            return null;
        }
    }

	public static void inicializarBD() {
	    try (Connection conn = conectar();
	         Statement stmt = conn.createStatement()) {
	        stmt.execute("""
	            CREATE TABLE IF NOT EXISTS libros (
	                id INTEGER PRIMARY KEY AUTOINCREMENT,
	                titulo TEXT,
	                autores TEXT,
	                isbn TEXT,
	                editorial TEXT,
	                anio INTEGER,
	                categoria TEXT,
	                ejemplares INTEGER,
	                disponibles INTEGER);
	        """);
	        stmt.execute("""
	            CREATE TABLE IF NOT EXISTS usuarios (
	                id INTEGER PRIMARY KEY,
	                nombre TEXT,
	                activo INTEGER,
	                sancionado INTEGER
	            );
	        """);
	
	        stmt.execute("""
	            CREATE TABLE IF NOT EXISTS prestamos (
	                id INTEGER PRIMARY KEY AUTOINCREMENT,
	                id_usuario INTEGER,
	                id_libro INTEGER,
	                fecha_prestamo TEXT,
	                fecha_devolucion_estimada TEXT,
	                fecha_devolucion_real TEXT,
	                estado TEXT,
	                FOREIGN KEY(id_usuario) REFERENCES usuarios(id),
	                FOREIGN KEY(id_libro) REFERENCES libros(id)
	            );
	        """);
	
	        System.out.println("Base de datos lista");
	
	    } 
	    catch (SQLException e) 
	    {
	        System.out.println("Error creando tablas: " + e.getMessage());
	    }
	}
	
	public static void insertarUsuariosIniciales() {
	    String sql = "INSERT OR IGNORE INTO usuarios (id, nombre, activo, sancionado) VALUES (?, ?, ?, ?)";
	    try (Connection conn = conectar();
	         var pstmt = conn.prepareStatement(sql)) {
	        // Usuario 1
	        pstmt.setInt(1, 1);
	        pstmt.setString(2, "Juan");
	        pstmt.setInt(3, 1);
	        pstmt.setInt(4, 0);
	        pstmt.executeUpdate();
	        // Usuario 2
	        pstmt.setInt(1, 2);
	        pstmt.setString(2, "Ana");
	        pstmt.setInt(3, 1);
	        pstmt.setInt(4, 0);
	        pstmt.executeUpdate();
	
	        System.out.println("Usuarios iniciales listos");
	    } 
	    catch (SQLException e) 
	    {
	        System.out.println("Error insertando usuarios: " + e.getMessage());
	    }
	}
}
