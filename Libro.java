package true_proyect;


public class Libro {

    private static int contador = 1;
    private int id;
    private String titulo;
    private String autores;
    private String isbn;
    private String editorial;
    private int anioPublicacion;
    private String categoria;
    private int ejemplares;
    private int disponibles;

    public Libro(String titulo, String autores, String isbn, String editorial, int anioPublicacion, String categoria, int ejemplares) {
        this.id = contador++;
        this.titulo = titulo;
        this.autores = autores;
        this.isbn = isbn;
        this.editorial = editorial;
        this.anioPublicacion = anioPublicacion;
        this.categoria = categoria;
        this.ejemplares = ejemplares;
        this.disponibles = ejemplares;
    }

	public Libro(int id, String titulo, String autores, String isbn,String editorial, int anioPublicacion,String categoria, int ejemplares, int disponibles) {
	    this.id = id;
	    this.titulo = titulo;
	    this.autores = autores;
	    this.isbn = isbn;
	    this.editorial = editorial;
	    this.anioPublicacion = anioPublicacion;
	    this.categoria = categoria;
	    this.ejemplares = ejemplares;
	    this.disponibles = disponibles;
	}

    public boolean prestar() 
    {
        if (disponibles > 0) 
        {
            disponibles--;
            return true;
        }
        return false;
    }

    public boolean devolver() 
    {
        if (disponibles < ejemplares) 
        {
            disponibles++;
            return true;
        }
        return false;
    }
    
	public int getId() { return id; }
	public String getAutores() { return autores; }
	public String getIsbn() { return isbn; }
	public String getEditorial() { return editorial; }
	public int getAnioPublicacion() { return anioPublicacion; }
	public String getCategoria() { return categoria; }
	public int getDisponibles() { return disponibles; }
    public String getTitulo() 
    {
        return titulo;
    }
    public int getEjemplares() 
    {
        return ejemplares;
    }

	@Override
	public String toString() {
	    return "ID: " + id +
	           "\nTítulo: " + titulo +
	           "\nAutor(es): " + autores +
	           "\nISBN: " + isbn +
	           "\nEditorial: " + editorial +
	           "\nAño: " + anioPublicacion +
	           "\nCategoría: " + categoria +
	           "\nStock: " + disponibles + "/" + ejemplares +
	           "\n------------------------";
	}
}
