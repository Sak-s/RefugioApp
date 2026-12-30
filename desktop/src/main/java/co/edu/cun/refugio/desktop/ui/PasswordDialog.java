package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.Optional;

/** Cambio de contraseña para la cuenta que tiene la sesión abierta. */
public final class PasswordDialog extends JDialog {
    private static final int WIDTH = 420;
    private final ApiClient client;
    private final JPasswordField current = new JPasswordField(24);
    private final JPasswordField password = new JPasswordField(24);
    private final JPasswordField confirmation = new JPasswordField(24);
    private final JLabel message = Theme.label(" ", Theme.BODY, Theme.DANGER);
    private final JButton save = Theme.primaryButton("Cambiar contraseña");

    public PasswordDialog(JFrame owner, ApiClient client) {
        super(owner, "Cambiar contraseña", true);
        this.client = client;
        JPanel header = column(Theme.MINT);
        header.setBorder(BorderFactory.createEmptyBorder(20, 32, 20, 32));
        add(header, Theme.label("SEGURIDAD", Theme.OVERLINE, Theme.TEAL), 4);
        add(header, Theme.label("Cambiar contraseña", Theme.TITLE.deriveFont(24f), Theme.TEXT), 0);

        JPanel form = column(Theme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(20, 32, 20, 32));
        addField(form, "Contraseña actual", current);
        addField(form, "Contraseña nueva (mínimo 8, con letras y números)", password);
        addField(form, "Confirmar contraseña", confirmation);
        save.setMaximumSize(new Dimension(WIDTH, 46));
        save.setPreferredSize(new Dimension(WIDTH, 46));
        add(form, save, 10);
        add(form, message, 0);

        JPanel content = new JPanel(new BorderLayout());
        content.add(header, BorderLayout.NORTH);
        content.add(form, BorderLayout.CENTER);
        setContentPane(content);
        save.addActionListener(event -> submit());
        getRootPane().setDefaultButton(save);
        getRootPane().registerKeyboardAction(event -> dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setResizable(false);
        pack();
        setLocationRelativeTo(owner);
    }

    private static JPanel column(Color background) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(background);
        return panel;
    }

    private static void add(JPanel panel, JComponent component, int gap) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
        panel.add(Box.createVerticalStrut(gap));
    }

    private static void addField(JPanel form, String text, JPasswordField field) {
        JLabel label = Theme.label(text, Theme.BODY.deriveFont(Font.BOLD, 14f), Theme.TEXT_2);
        label.setLabelFor(field);
        add(form, label, 6);
        field.setFont(Theme.BODY);
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JPanel box = Theme.roundedPanel(Theme.BACKGROUND, Theme.LINE, 16, 2);
        box.setLayout(new BorderLayout());
        box.add(field);
        box.add(LoginFrame.EyeToggleButton.forField(field), BorderLayout.EAST);
        box.setPreferredSize(new Dimension(WIDTH, 44));
        box.setMaximumSize(new Dimension(WIDTH, 44));
        add(form, box, 14);
    }

    public static Optional<String> validate(String current, String password, String confirmation) {
        if (current.isEmpty()) return Optional.of("Escribe tu contraseña actual.");
        Optional<String> rule = validateNew(password, confirmation);
        if (rule.isPresent()) return rule;
        if (password.equals(current)) return Optional.of("La contraseña nueva debe ser distinta de la actual.");
        return Optional.empty();
    }

    /** Regla de contraseña nueva, compartida con la recuperación desde el inicio de sesión. */
    static Optional<String> validateNew(String password, String confirmation) {
        if (!password.matches("(?s)(?=.*[A-Za-z])(?=.*\\p{Nd})[^\\n]{8,72}"))
            return Optional.of("La contraseña debe tener entre 8 y 72 caracteres, con letras y números.");
        if (!password.equals(confirmation)) return Optional.of("Las contraseñas nuevas no coinciden.");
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
        message.setText("<html><body style='width:" + (WIDTH - 110) + "px'>"
                + text.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
        pack();
    }
}
