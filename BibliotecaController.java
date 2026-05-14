package true_proyect;


import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class BibliotecaController {

    private BibliotecaModel model;
    public BibliotecaController(BibliotecaModel model) {
        this.model = model;
    }

    public boolean registrarLibro(String titulo, String autores, String isbn,String editorial, String anio,String categoria, String ejemplares) {

        if (titulo.isEmpty() || autores.isEmpty() || isbn.isEmpty() || editorial.isEmpty() || anio.isEmpty() || categoria.isEmpty() || ejemplares.isEmpty()) {
            return false;
        }

        try {
            int anioPub = Integer.parseInt(anio);
            int numEjemplares = Integer.parseInt(ejemplares);

            if (anioPub <= 0 || numEjemplares <= 0) return false;

            Libro libro = new Libro(
                    titulo, autores, isbn, editorial,
                    anioPub, categoria, numEjemplares
            );
            model.agregarLibro(libro);
            return true;

        } catch (NumberFormatException e) {
            return false;
        }
    }

    public void mostrarLibros() {
        var lista = model.listarLibros();

        if (lista.isEmpty()) {
            System.out.println("No hay libros registrados.");
            return;
        }
        for (Libro libro : lista) {
            System.out.println(libro);
        }
    }

	public String prestarLibro(int idUsuario, int idLibro,String fechaPrestamo,String fechaDevolucionEstimada) {
	
	    Usuario usuario = model.buscarUsuario(idUsuario);
	    if (usuario == null) return "❌ Usuario no existe";
	    if (!usuario.isActivo()) return "❌ Usuario inactivo";
	    if (usuario.isSancionado()) return "❌ Usuario sancionado";
	    String sqlStock = "SELECT disponibles FROM libros WHERE id = ?";
	    String sqlInsert = "INSERT INTO prestamos (id_usuario, id_libro, fecha_prestamo, fecha_devolucion_estimada, estado) VALUES (?, ?, ?, ?, 'Activo')";
	    String sqlUpdate = "UPDATE libros SET disponibles = disponibles - 1 WHERE id = ?";
	
	    try (Connection conn = ConexionSQLite.conectar()) {
	        conn.setAutoCommit(false);

	        try (PreparedStatement pstmtStock = conn.prepareStatement(sqlStock)) {
	            pstmtStock.setInt(1, idLibro);
	            ResultSet rs = pstmtStock.executeQuery();
	            if (!rs.next()) {
	                return "Libro no existe";
	            }
	            int disponibles = rs.getInt("disponibles");
	            if (disponibles <= 0) {
	                return "No hay stock disponible";
	            }
	        }
	
	        try (PreparedStatement pstmtInsert = conn.prepareStatement(sqlInsert)) {
	            pstmtInsert.setInt(1, idUsuario);
	            pstmtInsert.setInt(2, idLibro);
	            pstmtInsert.setString(3, fechaPrestamo);
	            pstmtInsert.setString(4, fechaDevolucionEstimada);
	            pstmtInsert.executeUpdate();
	        }
	
	        try (PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdate)) {
	            pstmtUpdate.setInt(1, idLibro);
	            pstmtUpdate.executeUpdate();
	        }
	
	        conn.commit();
	        return "Préstamo registrado correctamente";
	
	    } catch (SQLException e) {
	        return "Error BD: " + e.getMessage();
	    }
	}

	public String devolverLibro(int idPrestamo, String fechaDevolucion) {
	
	    String sqlPrestamo = "SELECT id_libro, estado FROM prestamos WHERE id = ?";
	    String sqlLibro = "SELECT disponibles FROM libros WHERE id = ?";
	    String sqlUpdatePrestamo = "UPDATE prestamos SET estado='Devuelto', fecha_devolucion_real=? WHERE id=?";
	    String sqlUpdateLibro = "UPDATE libros SET disponibles = disponibles + 1 WHERE id = ?";
	
	    try (Connection conn = ConexionSQLite.conectar()) {
	        conn.setAutoCommit(false);
	        int idLibro;
	        try (PreparedStatement pstmtPrestamo = conn.prepareStatement(sqlPrestamo)) {
	
	            pstmtPrestamo.setInt(1, idPrestamo);
	            ResultSet rs = pstmtPrestamo.executeQuery();
	            if (!rs.next()) {
	                return "Préstamo no existe";
	            }
	            if (!rs.getString("estado").equals("Activo")) {
	                return "El libro ya fue devuelto";
	            }
	            idLibro = rs.getInt("id_libro");
	        }
	
	        try (PreparedStatement pstmtUpdate = conn.prepareStatement(sqlUpdatePrestamo)) {
	            pstmtUpdate.setString(1, fechaDevolucion);
	            pstmtUpdate.setInt(2, idPrestamo);
	            pstmtUpdate.executeUpdate();
	        }
	
	        try (PreparedStatement pstmtLibro = conn.prepareStatement(sqlUpdateLibro)) {
	            pstmtLibro.setInt(1, idLibro);
	            pstmtLibro.executeUpdate();
	        }
	
	        conn.commit();
	        return "Libro devuelto correctamente";
	
	    } catch (SQLException e) {
	        return "Error BD: " + e.getMessage();
	    }
	}
}

