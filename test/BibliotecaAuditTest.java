package true_proyect.test;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import true_proyect.*;

import java.sql.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Suite de auditoría técnica — cubre cada bug encontrado en el análisis.
 * Cada test lleva el ID de bug correspondiente al informe.
 * Los tests que FALLAN en el código actual CONFIRMAN el bug.
 * Los tests que PASAN verifican comportamiento correcto existente.
 */
public class BibliotecaAuditTest {

    private BibliotecaController controller;
    private BibliotecaModel model;

    @BeforeAll
    static void initDB() {
        ConexionSQLite.inicializarBD();
    }

    @BeforeEach
    void setUp() {
        model = new BibliotecaModel();
        controller = new BibliotecaController(model);
        limpiarBD();
        ConexionSQLite.insertarUsuariosIniciales();
    }

    void limpiarBD() {
        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM prestamos");
            stmt.execute("DELETE FROM libros");
            stmt.execute("DELETE FROM sqlite_sequence WHERE name IN ('libros', 'prestamos')");
        } catch (Exception e) {
            System.out.println("Error limpiando BD: " + e.getMessage());
        }
    }

    // =========================================================
    // BUG-01: ISBN DUPLICADO PERMITIDO (viola RF-01)
    // =========================================================
    @Test
    @DisplayName("BUG-01 [ALTA] ISBN duplicado debe ser RECHAZADO (RF-01)")
    void testBug01IsbnDuplicadoRechazado() {
        boolean primero = controller.registrarLibro(
            "Java Avanzado", "Autor A", "978-0-13-468599-1",
            "Editorial X", "2020", "Tecnologia", "5"
        );
        assertTrue(primero, "El primer registro con ISBN nuevo debe ser exitoso");

        boolean segundo = controller.registrarLibro(
            "Otro Libro Distinto", "Autor B", "978-0-13-468599-1",
            "Editorial Y", "2021", "Ciencia", "3"
        );
        // FALLA en codigo actual: segundo = true (acepta duplicado)
        assertFalse(segundo,
            "BUG-01 CONFIRMADO: El segundo libro con ISBN '978-0-13-468599-1' fue ACEPTADO. " +
            "El sistema DEBE rechazar ISBN duplicados (RF-01 Criterio de Aceptacion)."
        );
    }

    @Test
    @DisplayName("BUG-01b [ALTA] BD no tiene UNIQUE constraint en isbn")
    void testBug01bEsquemaSinUniqueIsbn() throws Exception {
        // Insercion directa a BD para verificar que el esquema no impone UNIQUE
        String sql1 = "INSERT INTO libros (titulo,autores,isbn,editorial,anio,categoria,ejemplares,disponibles) " +
                      "VALUES ('Libro1','A','ISBN-DUP-TEST','Ed',2020,'Cat',5,5)";
        String sql2 = "INSERT INTO libros (titulo,autores,isbn,editorial,anio,categoria,ejemplares,disponibles) " +
                      "VALUES ('Libro2','B','ISBN-DUP-TEST','Ed',2020,'Cat',3,3)";

        try (var conn = ConexionSQLite.conectar(); var stmt = conn.createStatement()) {
            stmt.execute(sql1);
            // BUG: esta segunda insercion no deberia tener exito
            stmt.execute(sql2);
        }

        List<Libro> libros = model.listarLibros();
        long duplicados = libros.stream()
            .filter(l -> "ISBN-DUP-TEST".equals(l.getIsbn()))
            .count();

        // FALLA en codigo actual: duplicados = 2
        assertEquals(1, duplicados,
            "BUG-01b CONFIRMADO: La BD acepto " + duplicados +
            " libros con el mismo ISBN. Falta constraint UNIQUE en columna isbn."
        );
    }

    // =========================================================
    // BUG-02: RACE CONDITION / TOCTOU — STOCK NEGATIVO
    // =========================================================
    @Test
    @DisplayName("BUG-02 [CRITICA] Race condition — stock no puede ir negativo con prestamos concurrentes")
    void testBug02RaceConditionStockNegativo() throws InterruptedException {
        controller.registrarLibro(
            "Libro Unico", "Autor", "ISBN-RACE-01",
            "Editorial", "2020", "Cat", "1"
        );
        List<Libro> libros = model.listarLibros();
        assertFalse(libros.isEmpty(), "Debe haber un libro registrado");
        int idLibro = libros.get(0).getId();

        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger exitos = new AtomicInteger(0);
        AtomicInteger errores = new AtomicInteger(0);
        String fechaPrestamo = "2026-01-01";
        String fechaDev = "2026-01-10";

        Thread t1 = new Thread(() -> {
            try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            String r = controller.prestarLibro(1, idLibro, fechaPrestamo, fechaDev);
            if (r.contains("correctamente")) exitos.incrementAndGet();
            else errores.incrementAndGet();
        });

        Thread t2 = new Thread(() -> {
            try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            String r = controller.prestarLibro(2, idLibro, fechaPrestamo, fechaDev);
            if (r.contains("correctamente")) exitos.incrementAndGet();
            else errores.incrementAndGet();
        });

        t1.start();
        t2.start();
        latch.countDown();
        t1.join(5000);
        t2.join(5000);

        List<Libro> librosPost = model.listarLibros();
        int disponiblesPost = librosPost.get(0).getDisponibles();

        // PUEDE FALLAR en codigo actual: disponibles = -1 por race condition
        assertTrue(disponiblesPost >= 0,
            "BUG-02 CONFIRMADO: disponibles = " + disponiblesPost +
            " (NEGATIVO). Race condition: 2 hilos pasaron el check con stock=1. " +
            "Exitos: " + exitos.get() + " | Errores: " + errores.get()
        );
        assertTrue(exitos.get() <= 1,
            "BUG-02 CONFIRMADO: " + exitos.get() + " prestamos exitosos con solo 1 ejemplar disponible. " +
            "Solo 1 deberia haber tenido exito."
        );
    }

    // =========================================================
    // BUG-03: FOREIGN KEYS DESHABILITADAS
    // =========================================================
    @Test
    @DisplayName("BUG-03 [CRITICA] FK deshabilitadas — prestamo con entidades inexistentes debe fallar")
    void testBug03ForeignKeysDeshabilitadas() {
        String sql = "INSERT INTO prestamos " +
                     "(id_usuario, id_libro, fecha_prestamo, fecha_devolucion_estimada, estado) " +
                     "VALUES (99999, 99999, '2026-01-01', '2026-01-10', 'Activo')";

        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement()) {
            stmt.execute(sql);
            // Si llega aqui: la FK NO esta activa (bug confirmado)
            fail("BUG-03 CONFIRMADO: Insercion con FK violada (id_usuario=99999, id_libro=99999) fue ACEPTADA. " +
                 "ConexionSQLite.conectar() no ejecuta PRAGMA foreign_keys = ON."
            );
        } catch (AssertionError ae) {
            throw ae; // re-throw para que JUnit lo capture correctamente
        } catch (SQLException e) {
            // Comportamiento CORRECTO: deberia rechazarse por FK violation
            assertTrue(e.getMessage() != null && !e.getMessage().isEmpty(),
                "La excepcion debe tener mensaje de FK violation");
        }
    }

    @Test
    @DisplayName("BUG-03b [CRITICA] Verificacion: PRAGMA foreign_keys esta OFF por defecto")
    void testBug03bPragmaForeignKeysEsOff() throws Exception {
        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("PRAGMA foreign_keys")) {
            assertTrue(rs.next(), "El PRAGMA debe retornar resultado");
            int fkValue = rs.getInt(1);
            // FALLA en codigo actual: fkValue = 0 (FK deshabilitadas)
            assertEquals(1, fkValue,
                "BUG-03b CONFIRMADO: PRAGMA foreign_keys = " + fkValue +
                " (0 = DESHABILITADAS). ConexionSQLite.conectar() debe ejecutar PRAGMA foreign_keys = ON."
            );
        }
    }

    // =========================================================
    // BUG-04: SIN ROLLBACK EXPLICITO EN TRANSACCIONES
    // =========================================================
    @Test
    @DisplayName("BUG-04 [CRITICA] prestarLibro devuelve error BD sin rollback explicito documentado")
    void testBug04SinRollbackExplicito() {
        // Verificar que prestarLibro con libro inexistente no deja datos basura
        String resultado = controller.prestarLibro(1, 99999, "2026-01-01", "2026-01-10");

        // Verificar que no se insertaron prestamos huerfanos
        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT COUNT(*) as total FROM prestamos WHERE id_libro = 99999")) {
            assertTrue(rs.next());
            int total = rs.getInt("total");
            assertEquals(0, total,
                "BUG-04: Despues de un error, no deben quedar registros huerfanos en prestamos. " +
                "Encontrados: " + total + ". Mensaje del controlador: " + resultado
            );
        } catch (SQLException e) {
            fail("Error verificando prestamos huerfanos: " + e.getMessage());
        }
    }

    // =========================================================
    // BUG-05: INPUTS CON ESPACIOS PASAN VALIDACION (isEmpty vs isBlank)
    // =========================================================
    @Test
    @DisplayName("BUG-05 [ALTA] Titulo con solo espacios debe ser rechazado (isEmpty vs isBlank)")
    void testBug05TituloSoloEspaciosAceptado() {
        boolean resultado = controller.registrarLibro(
            "   ", "Autor", "ISBN-BLANK-01", "Editorial", "2020", "Cat", "5"
        );
        // FALLA en codigo actual: isEmpty("   ") = false -> pasa validacion
        assertFalse(resultado,
            "BUG-05 CONFIRMADO: Titulo con solo espacios '   ' fue ACEPTADO. " +
            "isEmpty() retorna false para strings con espacios. Usar isBlank() en su lugar."
        );
    }

    @Test
    @DisplayName("BUG-05b [ALTA] ISBN con solo espacios debe ser rechazado")
    void testBug05bIsbnSoloEspaciosAceptado() {
        boolean resultado = controller.registrarLibro(
            "Titulo Valido", "Autor", "   ", "Editorial", "2020", "Cat", "5"
        );
        // FALLA en codigo actual: ISBN "   " pasa isEmpty()
        assertFalse(resultado,
            "BUG-05b CONFIRMADO: ISBN con solo espacios '   ' fue ACEPTADO. Usar isBlank()."
        );
    }

    @Test
    @DisplayName("BUG-05c [ALTA] Autores con solo espacios debe ser rechazado")
    void testBug05cAutoresSoloEspaciosAceptado() {
        boolean resultado = controller.registrarLibro(
            "Titulo", "   ", "ISBN-BLANK-02", "Editorial", "2020", "Cat", "5"
        );
        assertFalse(resultado,
            "BUG-05c CONFIRMADO: Autores con solo espacios fue ACEPTADO. Usar isBlank()."
        );
    }

    // =========================================================
    // BUG-06: YEAR SIN VALIDACION DE RANGO
    // =========================================================
    @Test
    @DisplayName("BUG-06 [MEDIA] Anio de publicacion 99999 debe ser rechazado")
    void testBug06AnioFuturoExtremo() {
        boolean resultado = controller.registrarLibro(
            "Libro Futuro", "Autor", "ISBN-ANO-01", "Editorial", "99999", "Cat", "5"
        );
        // FALLA en codigo actual: 99999 > 0, pasa la validacion
        assertFalse(resultado,
            "BUG-06 CONFIRMADO: Anio 99999 fue ACEPTADO. " +
            "La validacion solo verifica anioPub <= 0 sin limite superior razonable."
        );
    }

    @Test
    @DisplayName("BUG-06b [MEDIA] Anio 1 (irreal) deberia ser rechazado")
    void testBug06bAnioUnoAceptado() {
        boolean resultado = controller.registrarLibro(
            "Libro Antiguo", "Autor", "ISBN-ANO-02", "Editorial", "1", "Cat", "5"
        );
        // FALLA en codigo actual: 1 > 0, pasa la validacion
        assertFalse(resultado,
            "BUG-06b CONFIRMADO: Anio '1' fue ACEPTADO. No hay rango minimo razonable (ej: >= 1000)."
        );
    }

    // =========================================================
    // BUG-07: SIN VALIDACION DE FECHAS
    // =========================================================
    @Test
    @DisplayName("BUG-07 [ALTA] Fecha de prestamo con formato invalido debe rechazarse")
    void testBug07FechaPrestamoFormatoInvalido() {
        controller.registrarLibro("Libro Fecha", "Autor", "ISBN-FECHA-01", "Ed", "2020", "Cat", "5");
        List<Libro> libros = model.listarLibros();
        int idLibro = libros.get(0).getId();

        String resultado = controller.prestarLibro(1, idLibro, "FECHA_INVALIDA", "OTRA_INVALIDA");

        // FALLA en codigo actual: fecha invalida se inserta como string en BD
        assertFalse(resultado.contains("correctamente"),
            "BUG-07 CONFIRMADO: Fecha 'FECHA_INVALIDA' fue ACEPTADA y el prestamo se registro. " +
            "No hay validacion de formato yyyy-MM-dd en prestarLibro()."
        );
    }

    @Test
    @DisplayName("BUG-07b [ALTA] Fecha devolucion anterior al prestamo debe rechazarse")
    void testBug07bFechaDevolucionAnteriorPrestamo() {
        controller.registrarLibro("Libro Logica", "Autor", "ISBN-FECHA-02", "Ed", "2020", "Cat", "5");
        List<Libro> libros = model.listarLibros();
        int idLibro = libros.get(0).getId();

        // Devolucion (2026-01-01) ANTES que prestamo (2026-06-01)
        String resultado = controller.prestarLibro(1, idLibro, "2026-06-01", "2026-01-01");

        // FALLA en codigo actual: logica de fechas no validada
        assertFalse(resultado.contains("correctamente"),
            "BUG-07b CONFIRMADO: Fecha devolucion '2026-01-01' ANTERIOR al prestamo '2026-06-01' fue ACEPTADA. " +
            "El sistema no valida que fechaDevolucion > fechaPrestamo."
        );
    }

    @Test
    @DisplayName("BUG-07c [ALTA] Fecha de devolucion invalida en devolverLibro debe rechazarse")
    void testBug07cFechaDevolucionInvalidaEnDevolver() {
        controller.registrarLibro("Libro Dev", "Autor", "ISBN-FECHA-03", "Ed", "2020", "Cat", "5");
        List<Libro> libros = model.listarLibros();
        int idLibro = libros.get(0).getId();
        controller.prestarLibro(1, idLibro, "2026-01-01", "2026-01-10");

        // Obtener ID del prestamo
        int idPrestamo = -1;
        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT id FROM prestamos ORDER BY id DESC LIMIT 1")) {
            if (rs.next()) idPrestamo = rs.getInt(1);
        } catch (Exception e) { fail("Error obteniendo prestamo"); }

        String resultado = controller.devolverLibro(idPrestamo, "FECHA-INVALIDA");
        // FALLA en codigo actual: acepta cualquier string como fecha de devolucion
        assertFalse(resultado.contains("correctamente"),
            "BUG-07c CONFIRMADO: Fecha de devolucion 'FECHA-INVALIDA' fue ACEPTADA en devolverLibro()."
        );
    }

    // =========================================================
    // BUG-08: IDs INCONSISTENTES — sqlite_sequence NO SE RESETEA
    // =========================================================
    @Test
    @DisplayName("BUG-08 [ALTA] IDs deben iniciar en 1 despues de limpiar la BD")
    void testBug08IdInconsistentePorSequence() {
        // Registrar y limpiar SIN resetear sqlite_sequence (como hace el test original)
        controller.registrarLibro("Libro1", "Autor", "ISBN-SEQ-01", "Ed", "2020", "Cat", "1");

        try (var conn = ConexionSQLite.conectar(); var stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM prestamos");
            stmt.execute("DELETE FROM libros");
            // BUG: NO se hace DELETE FROM sqlite_sequence
            // Lo que hace el test original (BibliotecaControllerTest.limpiarBD)
        } catch (Exception e) { fail("Error limpiando: " + e.getMessage()); }

        controller.registrarLibro("Libro2", "Autor", "ISBN-SEQ-02", "Ed", "2020", "Cat", "1");
        List<Libro> libros = model.listarLibros();
        assertFalse(libros.isEmpty(), "Debe haber un libro registrado");

        int idGenerado = libros.get(0).getId();
        // FALLA en codigo actual: idGenerado = 2 (o mayor), no 1
        assertEquals(1, idGenerado,
            "BUG-08 CONFIRMADO: Primer libro tras limpiar tiene ID=" + idGenerado + " en lugar de ID=1. " +
            "limpiarBD() en los tests no ejecuta DELETE FROM sqlite_sequence, " +
            "causando los 'libros invisibles' documentados en la seccion 6 del PDF."
        );
    }

    // =========================================================
    // BUG-09: RF-04 INCUMPLIDO — SIN BUSQUEDA POR CRITERIOS
    // =========================================================
    @Test
    @DisplayName("BUG-09 [ALTA] RF-04: buscarPorIsbn debe existir y funcionar")
    void testBug09BusquedaPorIsbnNoImplementada() throws NoSuchMethodException {
        // Verificar que BibliotecaModel tiene metodo de busqueda por ISBN
        // FALLA en codigo actual: el metodo no existe
        try {
            model.getClass().getMethod("buscarPorIsbn", String.class);
        } catch (NoSuchMethodException e) {
            fail("BUG-09 CONFIRMADO: BibliotecaModel no tiene metodo buscarPorIsbn(String). " +
                 "RF-04 requiere busqueda por ISBN, Titulo, Autor y Categoria. Ninguno implementado."
            );
        }
    }

    @Test
    @DisplayName("BUG-09b [ALTA] RF-04: buscarPorTitulo debe existir y funcionar")
    void testBug09bBusquedaPorTituloNoImplementada() {
        try {
            model.getClass().getMethod("buscarPorTitulo", String.class);
        } catch (NoSuchMethodException e) {
            fail("BUG-09b CONFIRMADO: BibliotecaModel no tiene metodo buscarPorTitulo(String). " +
                 "RF-04 requiere busqueda por titulo."
            );
        }
    }

    // =========================================================
    // BUG-10: ESTADO DISPONIBLE/NO DISPONIBLE NO MOSTRADO (RF-04)
    // =========================================================
    @Test
    @DisplayName("BUG-10 [MEDIA] toString() de Libro debe incluir estado Disponible/No disponible")
    void testBug10EstadoLibroNoMostrado() {
        controller.registrarLibro("Libro Sin Stock", "Autor", "ISBN-ESTADO-01", "Ed", "2020", "Cat", "1");
        List<Libro> libros = model.listarLibros();
        Libro libro = libros.get(0);

        String representacion = libro.toString();

        // FALLA en codigo actual: toString() no incluye "Disponible" ni "No disponible"
        assertTrue(
            representacion.contains("Disponible") || representacion.contains("No disponible"),
            "BUG-10 CONFIRMADO: toString() de Libro no incluye estado 'Disponible'/'No disponible'. " +
            "RF-04 criterio de aceptacion requiere mostrar el estado explicito. " +
            "Representacion actual: [" + representacion.replace("\n", " | ") + "]"
        );
    }

    // =========================================================
    // BUG-11: EJEMPLARES = 0 RECHAZADOS (comportamiento correcto existente)
    // =========================================================
    @Test
    @DisplayName("BUG-11 [VERIFICA] Ejemplares=0 debe rechazarse (validacion correcta)")
    void testBug11EjemplaresCeroRechazado() {
        boolean resultado = controller.registrarLibro(
            "Libro", "Autor", "ISBN-EJ-01", "Ed", "2020", "Cat", "0"
        );
        assertFalse(resultado, "Ejemplares=0 debe ser rechazado correctamente");
    }

    @Test
    @DisplayName("BUG-11b [VERIFICA] Ejemplares negativos deben rechazarse")
    void testBug11bEjemplaresNegativos() {
        boolean resultado = controller.registrarLibro(
            "Libro", "Autor", "ISBN-EJ-02", "Ed", "2020", "Cat", "-5"
        );
        assertFalse(resultado, "Ejemplares negativos deben ser rechazados");
    }

    // =========================================================
    // BUG-12: STOCK CON 0 DISPONIBLES BLOQUEA PRESTAMO (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-12 [VERIFICA] Stock=0 debe impedir prestamo")
    void testBug12PrestamoConStockCero() {
        controller.registrarLibro("Libro 1EJ", "Autor", "ISBN-STOCK-01", "Ed", "2020", "Cat", "1");
        List<Libro> libros = model.listarLibros();
        int idLibro = libros.get(0).getId();

        String r1 = controller.prestarLibro(1, idLibro, "2026-01-01", "2026-01-10");
        assertTrue(r1.contains("correctamente"), "Primer prestamo (stock=1) debe funcionar");

        String r2 = controller.prestarLibro(2, idLibro, "2026-01-01", "2026-01-10");
        assertFalse(r2.contains("correctamente"),
            "Segundo prestamo con stock=0 debe ser rechazado. Resultado: " + r2
        );

        List<Libro> post = model.listarLibros();
        assertTrue(post.get(0).getDisponibles() >= 0,
            "Disponibles no puede ser negativo: " + post.get(0).getDisponibles()
        );
    }

    // =========================================================
    // BUG-13: DOBLE DEVOLUCION RECHAZADA (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-13 [VERIFICA] Doble devolucion del mismo prestamo debe rechazarse")
    void testBug13DobleDevolucionRechazada() {
        controller.registrarLibro("Libro Dev", "Autor", "ISBN-DEV-01", "Ed", "2020", "Cat", "5");
        List<Libro> libros = model.listarLibros();
        int idLibro = libros.get(0).getId();
        controller.prestarLibro(1, idLibro, "2026-01-01", "2026-01-10");

        int idPrestamo = obtenerUltimoIdPrestamo();
        assertTrue(idPrestamo > 0, "Debe existir un prestamo");

        String r1 = controller.devolverLibro(idPrestamo, "2026-01-05");
        assertTrue(r1.contains("correctamente"), "Primera devolucion debe ser exitosa");

        String r2 = controller.devolverLibro(idPrestamo, "2026-01-06");
        assertFalse(r2.contains("correctamente"),
            "Segunda devolucion del mismo prestamo debe ser rechazada. Resultado: " + r2
        );
    }

    // =========================================================
    // BUG-14: STOCK SE RESTAURA AL DEVOLVER (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-14 [VERIFICA] Stock debe restaurarse correctamente al devolver")
    void testBug14StockRestauraAlDevolver() {
        controller.registrarLibro("Libro Stock", "Autor", "ISBN-RES-01", "Ed", "2020", "Cat", "3");
        List<Libro> libros = model.listarLibros();
        int idLibro = libros.get(0).getId();

        controller.prestarLibro(1, idLibro, "2026-01-01", "2026-01-10");
        assertEquals(2, model.listarLibros().get(0).getDisponibles(),
            "Disponibles debe ser 2 despues de prestar 1 de 3"
        );

        int idPrestamo = obtenerUltimoIdPrestamo();
        controller.devolverLibro(idPrestamo, "2026-01-05");
        assertEquals(3, model.listarLibros().get(0).getDisponibles(),
            "Disponibles debe restaurarse a 3 despues de la devolucion"
        );
    }

    // =========================================================
    // BUG-15: USUARIO SANCIONADO BLOQUEADO (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-15 [VERIFICA] Usuario sancionado debe ser bloqueado (RF-02)")
    void testBug15UsuarioSancionadoBloqueado() throws Exception {
        try (var conn = ConexionSQLite.conectar();
             var pstmt = conn.prepareStatement(
                 "INSERT OR REPLACE INTO usuarios (id, nombre, activo, sancionado) VALUES (?, ?, ?, ?)")) {
            pstmt.setInt(1, 99);
            pstmt.setString(2, "UsuarioSancionado");
            pstmt.setInt(3, 1);
            pstmt.setInt(4, 1);
            pstmt.executeUpdate();
        }

        controller.registrarLibro("Libro Test", "Autor", "ISBN-SANC-01", "Ed", "2020", "Cat", "5");
        int idLibro = model.listarLibros().get(0).getId();

        String resultado = controller.prestarLibro(99, idLibro, "2026-01-01", "2026-01-10");
        assertFalse(resultado.contains("correctamente"),
            "Usuario sancionado no debe poder hacer prestamos. Resultado: " + resultado
        );
    }

    // =========================================================
    // BUG-16: USUARIO INACTIVO BLOQUEADO (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-16 [VERIFICA] Usuario inactivo debe ser bloqueado (RF-02)")
    void testBug16UsuarioInactivoBloqueado() throws Exception {
        try (var conn = ConexionSQLite.conectar();
             var pstmt = conn.prepareStatement(
                 "INSERT OR REPLACE INTO usuarios (id, nombre, activo, sancionado) VALUES (?, ?, ?, ?)")) {
            pstmt.setInt(1, 98);
            pstmt.setString(2, "UsuarioInactivo");
            pstmt.setInt(3, 0);
            pstmt.setInt(4, 0);
            pstmt.executeUpdate();
        }

        controller.registrarLibro("Libro Inact", "Autor", "ISBN-INAC-01", "Ed", "2020", "Cat", "5");
        int idLibro = model.listarLibros().get(0).getId();

        String resultado = controller.prestarLibro(98, idLibro, "2026-01-01", "2026-01-10");
        assertFalse(resultado.contains("correctamente"),
            "Usuario inactivo no debe poder hacer prestamos. Resultado: " + resultado
        );
    }

    // =========================================================
    // BUG-17: PRESTAMO CON USUARIO INEXISTENTE RECHAZADO (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-17 [VERIFICA] Prestamo con usuario inexistente debe rechazarse (RF-02)")
    void testBug17PrestamoUsuarioInexistente() {
        controller.registrarLibro("Libro USR", "Autor", "ISBN-USR-01", "Ed", "2020", "Cat", "5");
        int idLibro = model.listarLibros().get(0).getId();

        String resultado = controller.prestarLibro(99999, idLibro, "2026-01-01", "2026-01-10");
        assertFalse(resultado.contains("correctamente"),
            "Prestamo con usuario inexistente debe ser rechazado. Resultado: " + resultado
        );
    }

    // =========================================================
    // BUG-18: PRESTAMO CON LIBRO INEXISTENTE RECHAZADO (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-18 [VERIFICA] Prestamo con libro inexistente debe rechazarse (RF-02)")
    void testBug18PrestamoLibroInexistente() {
        String resultado = controller.prestarLibro(1, 99999, "2026-01-01", "2026-01-10");
        assertFalse(resultado.contains("correctamente"),
            "Prestamo con libro inexistente debe ser rechazado. Resultado: " + resultado
        );
    }

    // =========================================================
    // BUG-19: DEVOLUCION PRESTAMO INEXISTENTE MANEJADA (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-19 [VERIFICA] Devolver prestamo inexistente debe retornar error claro")
    void testBug19DevolverPrestamoInexistente() {
        String resultado = controller.devolverLibro(99999, "2026-01-10");
        assertFalse(resultado.isEmpty(), "Debe retornar un mensaje de error");
        assertFalse(resultado.contains("correctamente"),
            "No debe indicar exito para prestamo inexistente. Resultado: " + resultado
        );
    }

    // =========================================================
    // BUG-20: TODOS LOS CAMPOS VACIOS RECHAZADOS (correcto)
    // =========================================================
    @Test
    @DisplayName("BUG-20 [VERIFICA] Registro con todos los campos vacios debe fallar")
    void testBug20CamposVaciosRechazados() {
        boolean resultado = controller.registrarLibro("", "", "", "", "", "", "");
        assertFalse(resultado, "Registro con todos los campos vacios debe fallar");
    }

    // =========================================================
    // UTILIDADES
    // =========================================================
    private int obtenerUltimoIdPrestamo() {
        try (var conn = ConexionSQLite.conectar();
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("SELECT id FROM prestamos ORDER BY id DESC LIMIT 1")) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            System.out.println("Error obteniendo ultimo prestamo: " + e.getMessage());
        }
        return -1;
    }
}
