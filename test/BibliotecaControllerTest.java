package true_proyect.test;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import true_proyect.*;

public class BibliotecaControllerTest {
    private BibliotecaController controller;
    private BibliotecaModel model;

  //limpia bd (para datos que ya están en la bd, sino da errores)
    @BeforeEach
    void setUp() {
        model = new BibliotecaModel();
        controller = new BibliotecaController(model);

        limpiarBD();
    }
    void limpiarBD() {
        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM prestamos");
            stmt.execute("DELETE FROM libros");
        } catch (Exception e) {
            System.out.println("Error limpiando BD");
        }
    }

    //registro valido
    @Test
    void registrarLibroCorrecto() {
        boolean resultado = controller.registrarLibro("Libro Test", "Autor", "123", "Editorial", "2020", "Categoria", "5");
        assertTrue(resultado);
    }
    //registro invalido
    @Test
    void registrarLibroInvalido() {
        boolean resultado = controller.registrarLibro("", "", "", "", "", "", "");
        assertFalse(resultado);
    }
    //verificar libros
    @Test
    void listarLibrosNoVacio() {
        controller.registrarLibro("Libro A", "Autor", "123", "Edit", "2020", "Cat", "3");
        assertFalse(model.listarLibros().isEmpty());
    }
}
