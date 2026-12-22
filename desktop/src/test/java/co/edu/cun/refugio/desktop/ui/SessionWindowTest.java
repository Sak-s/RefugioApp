package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import co.edu.cun.refugio.desktop.api.SessionExpiredException;
import com.sun.net.httpserver.HttpServer;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Prueba gráfica independiente con servidor local simulado; no usa cuentas reales. */
public final class SessionWindowTest {
    private static final String MESSAGE = "Tu sesión se cerró porque cambiaste tu contraseña o correo en otro dispositivo, o porque venció. Inicia sesión de nuevo.";
    private SessionWindowTest() { }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.util.prefs.PreferencesFactory", "co.edu.cun.refugio.desktop.FailingPreferencesFactory");
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String data = response(path);
            byte[] body = data.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(path.equals("/expired") ? 401 : 200, body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        LoginFrame[] login = new LoginFrame[1];
        ApiClient[] client = new ApiClient[1];
        try {
            SwingUtilities.invokeAndWait(() -> setup(login, client, server.getAddress().getPort()));
            Map<String, Object> user = client[0].login("admin@example.com", "Prueba123");
            SwingUtilities.invokeAndWait(() -> openPanel(login[0], client[0], user));
            try { client[0].getObject("/expired"); throw new AssertionError("Faltó el 401"); }
            catch (SessionExpiredException expected) { /* cierre centralizado */ }
            SwingUtilities.invokeAndWait(() -> verify(login[0], client[0]));
            System.out.println("Ventana: 401 regresa al inicio y muestra el aviso; fallo de borrado informado.");
        } finally {
            SwingUtilities.invokeAndWait(() -> { for (java.awt.Window window : java.awt.Window.getWindows()) window.dispose(); });
            server.stop(0);
        }
    }

    private static String response(String path) {
        if (path.equals("/api/auth/login")) return "{\"access_token\":\"test-token\",\"user\":{\"name\":\"Prueba\",\"role\":\"admin\"}}";
        if (path.equals("/api/auth/me")) return "{\"name\":\"Prueba\",\"email\":\"admin@example.com\",\"role\":\"admin\"}";
        if (path.equals("/api/exercises")) return "[]";
        if (path.equals("/api/admin/users-page")) return "{\"items\":[],\"total\":0}";
        return "{}";
    }

    private static void setup(LoginFrame[] login, ApiClient[] client, int port) {
        try {
            login[0] = new LoginFrame();
            ((JTextField) field(login[0], "serverField")).setText("http://127.0.0.1:" + port);
            Method create = LoginFrame.class.getDeclaredMethod("createClient");
            create.setAccessible(true);
            client[0] = (ApiClient) create.invoke(login[0]);
            login[0].setVisible(true);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }

    private static void openPanel(LoginFrame login, ApiClient client, Map<String, Object> user) {
        try {
            Method method = LoginFrame.class.getDeclaredMethod("onLoggedIn", ApiClient.class, Map.class);
            method.setAccessible(true);
            method.invoke(login, client, user);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }

    private static void verify(LoginFrame login, ApiClient client) {
        try {
            JLabel error = (JLabel) field(login, "errorLabel");
            if (!login.isShowing() || client.sessionToken() != null) throw new AssertionError("No volvió al inicio o conservó el token");
            if (!error.getText().contains(MESSAGE) || !error.getText().contains("Windows no permitió"))
                throw new AssertionError("El mensaje no refleja el cierre y el fallo de almacenamiento");
            if (field(login, "mainFrame") != null) throw new AssertionError("El panel sigue abierto");
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }

    private static Object field(Object object, String name) throws ReflectiveOperationException {
        Field field = object.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(object);
    }
}
