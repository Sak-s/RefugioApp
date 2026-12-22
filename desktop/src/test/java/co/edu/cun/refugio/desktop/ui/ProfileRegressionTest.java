package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Verifica que recargar la cuenta no destruya una edición en curso. */
public final class ProfileRegressionTest {
    private ProfileRegressionTest() { }

    public static void verify() {
        try {
            SwingUtilities.invokeAndWait(() -> {
                ProfilePanel panel = new ProfilePanel(new ApiClient("http://127.0.0.1:9"), name -> { });
                Map<String, Object> account = Map.of("name", "Original", "email", "original@example.com", "role", "admin");
                panel.showProfile(account);
                List<JTextField> fields = new ArrayList<>();
                collect(panel, fields);
                fields.get(0).setText("Edición sin guardar");
                panel.showProfile(Map.of("name", "Recarga", "email", "recarga@example.com", "role", "admin"));
                if (!fields.get(0).getText().equals("Edición sin guardar")) throw new AssertionError("La recarga borró el nombre editado");
                if (!fields.get(1).getText().equals("original@example.com")) throw new AssertionError("La recarga modificó parte del formulario");
            });
        } catch (Exception error) { throw new AssertionError(error); }
    }

    private static void collect(Container container, List<JTextField> fields) {
        for (Component child : container.getComponents()) {
            if (child instanceof JTextField field) fields.add(field);
            else if (child instanceof Container nested) collect(nested, fields);
        }
    }
}
