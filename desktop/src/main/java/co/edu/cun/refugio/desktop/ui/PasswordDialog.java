package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.Optional;

/** Cambio de contraseña para la cuenta que tiene la sesión abierta. */
public final class PasswordDialog extends JDialog {
    private final ApiClient client;
    private final JPasswordField current = new JPasswordField(24);
    private final JPasswordField password = new JPasswordField(24);
    private final JPasswordField confirmation = new JPasswordField(24);
    private final JLabel message = Theme.label(" ", Theme.BODY, Theme.DANGER);
    private final JButton save = Theme.primaryButton("Cambiar contraseña");

    public PasswordDialog(JFrame owner, ApiClient client) {
        super(owner, "Cambiar contraseña", true);
        this.client = client;
        JPanel form = Theme.roundedPanel(Theme.CARD, Theme.LINE, 20, 24);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        addField(form, "Contraseña actual", current);
        addField(form, "Contraseña nueva", password);
        addField(form, "Confirmar contraseña", confirmation);
        form.add(message);
        form.add(Box.createVerticalStrut(12));
        form.add(save);
        save.addActionListener(event -> submit());
        setContentPane(form);
        getRootPane().setDefaultButton(save);
        pack();
        setLocationRelativeTo(owner);
    }

    private static void addField(JPanel form, String text, JPasswordField field) {
        JLabel label = Theme.label(text, Theme.BODY, Theme.TEXT);
        label.setLabelFor(field);
        field.setFont(Theme.BODY);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        form.add(label);
        form.add(field);
        form.add(Box.createVerticalStrut(10));
    }

    public static Optional<String> validate(String current, String password, String confirmation) {
        if (current.isEmpty()) return Optional.of("Escribe tu contraseña actual.");
        if (!password.matches("(?s)(?=.*[A-Za-z])(?=.*\\p{Nd})[^\\n]{8,72}"))
            return Optional.of("La contraseña debe tener entre 8 y 72 caracteres, con letras y números.");
        if (!password.equals(confirmation)) return Optional.of("Las contraseñas nuevas no coinciden.");
        if (password.equals(current)) return Optional.of("La contraseña nueva debe ser distinta de la actual.");
        return Optional.empty();
    }

    private void submit() {
        char[] currentChars = current.getPassword();
        char[] passwordChars = password.getPassword();
        char[] confirmationChars = confirmation.getPassword();
        String oldValue = new String(currentChars);
        String newValue = new String(passwordChars);
        Optional<String> error = validate(oldValue, newValue, new String(confirmationChars));
        Arrays.fill(currentChars, '\0'); Arrays.fill(passwordChars, '\0'); Arrays.fill(confirmationChars, '\0');
        if (error.isPresent()) { showMessage(error.get()); return; }
        save.setEnabled(false);
        Theme.runAsync(() -> client.changePassword(oldValue, newValue), saved -> {
            dispose();
            String text = "Contraseña actualizada. Cerramos tus otras sesiones.";
            if (!saved) text += " No se pudo guardar la nueva sesión en Windows; tendrás que iniciar sesión la próxima vez.";
            JOptionPane.showMessageDialog(getOwner(), text);
        }, failure -> { save.setEnabled(true); showMessage(failure); });
    }

    private void showMessage(String text) {
        message.setText("<html>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</html>");
        pack();
    }
}
