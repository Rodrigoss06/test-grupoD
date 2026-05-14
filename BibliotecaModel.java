package true_proyect;



import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BibliotecaModel {

    public void agregarLibro(Libro libro) {

        String sql = "INSERT INTO libros (titulo, autores, isbn, editorial, anio, categoria, ejemplares, disponibles) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConexionSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, libro.getTitulo());
            pstmt.setString(2, libro.getAutores());
            pstmt.setString(3, libro.getIsbn());
            pstmt.setString(4, libro.getEditorial());
            pstmt.setInt(5, libro.getAnioPublicacion());
            pstmt.setString(6, libro.getCategoria());
            pstmt.setInt(7, libro.getEjemplares());
            pstmt.setInt(8, libro.getEjemplares());

            pstmt.executeUpdate();

        } catch (SQLException e) {
            System.out.println("Error al insertar libro: " + e.getMessage());
        }
    }

    public List<Libro> listarLibros() {
        List<Libro> lista = new ArrayList<>();

        String sql = "SELECT * FROM libros";

        try (Connection conn = ConexionSQLite.conectar();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {

				Libro libro = new Libro(rs.getInt("id"),rs.getString("titulo"),rs.getString("autores"),rs.getString("isbn"),rs.getString("editorial"),rs.getInt("anio"),rs.getString("categoria"),rs.getInt("ejemplares"),rs.getInt("disponibles"));
                lista.add(libro);
            }

        } catch (SQLException e) {
            System.out.println("Error al listar libros: " + e.getMessage());
        }

        return lista;
    }

    public Libro buscarLibro(int id) {
        String sql = "SELECT * FROM libros WHERE id = ?";

        try (Connection conn = ConexionSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
				return new Libro(
				    rs.getInt("id"),
				    rs.getString("titulo"),
				    rs.getString("autores"),
				    rs.getString("isbn"),
				    rs.getString("editorial"),
				    rs.getInt("anio"),
				    rs.getString("categoria"),
				    rs.getInt("ejemplares"),
				    rs.getInt("disponibles")
				);
            }

        } catch (SQLException e) {
            System.out.println("Error al buscar libro");
        }
        return null;
    }

    public Usuario buscarUsuario(int id) {
        String sql = "SELECT * FROM usuarios WHERE id = ?";

        try (Connection conn = ConexionSQLite.conectar();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return new Usuario(rs.getInt("id"),rs.getString("nombre"),rs.getInt("activo") == 1,rs.getInt("sancionado") == 1);
            }

        } 
        catch (SQLException e) 
        {
            System.out.println("Error al buscar usuario");
        }

        return null;
    }


	public boolean agregarPrestamo(int idUsuario, int idLibro,String fechaPrestamo,String fechaDevolucionEstimada) {
	
	    String sql = "INSERT INTO prestamos (id_usuario, id_libro, fecha_prestamo, fecha_devolucion_estimada, estado) VALUES (?, ?, ?, ?, 'Activo')";
	    try (Connection conn = ConexionSQLite.conectar();
	        PreparedStatement pstmt = conn.prepareStatement(sql)) {
	        pstmt.setInt(1, idUsuario);
	        pstmt.setInt(2, idLibro);
	        pstmt.setString(3, fechaPrestamo);
	        pstmt.setString(4, fechaDevolucionEstimada);
	        pstmt.executeUpdate();
	        return true;
	    } catch (SQLException e) {
	        System.out.println("Error al registrar préstamo: " + e.getMessage());
	        return false;
	    }
	}

	public boolean existePrestamo(int id) {
	    String sql = "SELECT 1 FROM prestamos WHERE id = ?";
	    try (Connection conn = ConexionSQLite.conectar();
	        PreparedStatement pstmt = conn.prepareStatement(sql)) {
	        pstmt.setInt(1, id);
	        ResultSet rs = pstmt.executeQuery();
	        return rs.next();
	    } catch (SQLException e) {
	        System.out.println("Error buscando préstamo: " + e.getMessage());
	        return false;
	    }
	}

	public boolean actualizarStock(int idLibro, int nuevosDisponibles) {
	    String sql = "UPDATE libros SET disponibles = ? WHERE id = ?";
	    try (Connection conn = ConexionSQLite.conectar();
	        PreparedStatement pstmt = conn.prepareStatement(sql)) {
	        pstmt.setInt(1, nuevosDisponibles);
	        pstmt.setInt(2, idLibro);
	        pstmt.executeUpdate();
	        return true;
	    } catch (SQLException e) {
	        System.out.println("Error actualizando stock: " + e.getMessage());
	        return false;
	    }
	}
	
	public void listarPrestamos() {
	
	    String sql = "SELECT * FROM prestamos";
	    try (Connection conn = ConexionSQLite.conectar();
	        Statement stmt = conn.createStatement();
	        ResultSet rs = stmt.executeQuery(sql)) {
	        while (rs.next()) 
	        {
	            System.out.println(
	                "ID: " + rs.getInt("id") +
	                " | Libro: " + rs.getInt("id_libro") +
	                " | Usuario: " + rs.getInt("id_usuario") +
	                " | Estado: " + rs.getString("estado")
	            );
	        }
	    } catch (SQLException e) {
	        System.out.println("Error listando préstamos");
	    }
	}
}

