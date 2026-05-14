package true_proyect;

import java.util.Scanner;

public class BibliotecaView {

    private BibliotecaController controller;
    private BibliotecaModel model;
    private Scanner scanner;

    public BibliotecaView() {
        model = new BibliotecaModel();
        controller = new BibliotecaController(model);
        scanner = new Scanner(System.in);

        mostrarMenu();
    }

    private void mostrarMenu() {
        int opcion = -1;
        do {
            System.out.println("\n===== BIBLIOTECA =====");
            System.out.println("1. Registrar libro");
            System.out.println("2. Consultar disponibilidad");
            System.out.println("3. Prestar libro");
            System.out.println("4. Devolver libro");
            System.out.println("0. Salir");
            System.out.print("Seleccione una opción: ");

            if (!scanner.hasNextInt()) {
                System.out.println("Debe ingresar un número.");
                scanner.nextLine();
                continue;
            }

            opcion = scanner.nextInt();
            scanner.nextLine();

            switch (opcion) {
                case 1 -> registrarLibro();
                case 2 -> controller.mostrarLibros();
                case 3 -> prestarLibro();
                case 4 -> devolverLibro();
                case 0 -> System.out.println("Saliendo...");
                default -> System.out.println("Opción inválida.");
            }

        } while (opcion != 0);
    }

    private void registrarLibro() {
        System.out.print("Título: ");
        String titulo = scanner.nextLine();
        System.out.print("Autor(es): ");
        String autores = scanner.nextLine();
        System.out.print("ISBN: ");
        String isbn = scanner.nextLine();
        System.out.print("Editorial: ");
        String editorial = scanner.nextLine();
        System.out.print("Año: ");
        String anio = scanner.nextLine();
        System.out.print("Categoría: ");
        String categoria = scanner.nextLine();
        System.out.print("Ejemplares: ");
        String ejemplares = scanner.nextLine();
        boolean ok = controller.registrarLibro(
                titulo, autores, isbn, editorial,
                anio, categoria, ejemplares
        );

        if (ok) {
            System.out.println("Libro registrado correctamente.");
        } else {
            System.out.println("Error en los datos.");
        }
    }

    private void prestarLibro() {
        System.out.println("\nLIBROS DISPONIBLES:");
        controller.mostrarLibros();
        System.out.println("\nUSUARIOS DISPONIBLES:");
        mostrarUsuarios();
        int idUser;
        int idLibro;

        while (true) {
            System.out.print("ID Usuario: ");

            if (!scanner.hasNextInt()) {
                System.out.println("Debe ingresar un número.");
                scanner.nextLine();
                continue;
            }
            idUser = scanner.nextInt();
            scanner.nextLine();

            if (idUser <= 0) {
                System.out.println("ID inválido.");
                continue;
            }
            if (model.buscarUsuario(idUser) == null) {
                System.out.println("Usuario no existe.");
                continue;
            }
            break;
        }

        while (true) {
            System.out.print("ID Libro: ");
            if (!scanner.hasNextInt()) {
                System.out.println("Debe ingresar un número.");
                scanner.nextLine();
                continue;
            }

            idLibro = scanner.nextInt();
            scanner.nextLine();

            if (idLibro <= 0) {
                System.out.println("ID inválido.");
                continue;
            }

            if (model.buscarLibro(idLibro) == null) {
                System.out.println("Libro no existe.");
                continue;
            }
            break;
        }

        System.out.print("Fecha préstamo (yyyy-MM-dd): ");
        String f1 = scanner.nextLine();
        System.out.print("Fecha devolución estimada: ");
        String f2 = scanner.nextLine();
        String resultado = controller.prestarLibro(idUser, idLibro, f1, f2);
        System.out.println(resultado);
    }

    private void devolverLibro() {

		System.out.println("\nPRÉSTAMOS:");
		model.listarPrestamos();
        int idPrestamo;
        while (true) {
            System.out.print("ID Préstamo: ");
            if (!scanner.hasNextInt()) {
                System.out.println("Debe ingresar un número.");
                scanner.nextLine();
                continue;
            }
            idPrestamo = scanner.nextInt();
            scanner.nextLine();
            if (idPrestamo <= 0) {
                System.out.println("ID inválido.");
                continue;
            }
            if (!model.existePrestamo(idPrestamo)) {
                System.out.println("Préstamo no existe.");
                continue;
            }
            break;
        }
        System.out.print("Fecha devolución (yyyy-MM-dd): ");
        String fecha = scanner.nextLine();
        String resultado = controller.devolverLibro(idPrestamo, fecha);
        System.out.println(resultado);
    }

    private void mostrarUsuarios() {
        try {
            var conn = ConexionSQLite.conectar();
            var stmt = conn.createStatement();
            var rs = stmt.executeQuery("SELECT * FROM usuarios");
            while (rs.next()) 
            {
            	System.out.println("ID: " + rs.getInt("id") + " | Nombre: " + rs.getString("nombre"));
            }
        } catch (Exception e) {
            System.out.println("Error mostrando usuarios");
        }
    }
}

