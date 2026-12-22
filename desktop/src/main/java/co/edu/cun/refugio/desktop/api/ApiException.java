package co.edu.cun.refugio.desktop.api;

/** Error de la API con un mensaje listo para mostrar al usuario. */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;

    public ApiException(String message, int status) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
