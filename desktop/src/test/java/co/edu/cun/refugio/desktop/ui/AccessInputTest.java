package co.edu.cun.refugio.desktop.ui;

/** Entradas de la pantalla de acceso: enlace de recuperación y dirección del servidor. */
public final class AccessInputTest {
    private AccessInputTest() { }

    public static void recoveryToken() {
        check("abc_DEF-123456".equals(RecoverPasswordDialog.extractToken(" /restablecer.html?token=abc_DEF-123456 ")), "enlace relativo");
        check("abc123456789".equals(RecoverPasswordDialog.extractToken("https://x.co/restablecer.html?token=abc123456789&a=1")), "enlace completo");
        check("abc123456789".equals(RecoverPasswordDialog.extractToken("abc123456789")), "solo el código");
        check(RecoverPasswordDialog.extractToken("   ").isEmpty(), "vacío");
    }

    public static void serverUrl() {
        check(LoginFrame.isServerUrl("http://localhost:8000"), "local");
        check(LoginFrame.isServerUrl("https://refugio.example.com"), "https");
        check(!LoginFrame.isServerUrl("localhost:8000"), "sin esquema");
        check(!LoginFrame.isServerUrl("http://"), "sin host");
        check(!LoginFrame.isServerUrl("con espacios"), "inválida");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
