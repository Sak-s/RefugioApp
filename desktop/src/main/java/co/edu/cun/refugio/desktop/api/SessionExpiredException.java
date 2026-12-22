package co.edu.cun.refugio.desktop.api;

/** Indica que el cierre de sesión ya se notificó de forma centralizada. */
public final class SessionExpiredException extends ApiException {
    private static final long serialVersionUID = 1L;
    public SessionExpiredException() { super("Sesión cerrada", 401); }
}
