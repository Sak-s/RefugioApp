package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.*;
import java.awt.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Recuperación de contraseña en dos pasos: pedir el enlace y crear la contraseña con su código. */
public final class RecoverPasswordDialog extends JDialog {
    private static final int WIDTH = 420;
    private static final String REQUEST = "pedir";
    private static final String RESET = "crear";

    private final ApiClient client;
    private final JTextField email = new JTextField();
    private final JTextField link = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JPasswordField confirmation = new JPasswordField();
    private final JLabel step = Theme.label(" ", Theme.OVERLINE, Theme.TEAL);
    private final JLabel message = Theme.label(" ", Theme.BODY.deriveFont(14f), Theme.TEXT_2);
    private final JButton send = Theme.primaryButton("Enviar enlace");
    private final JButton save = Theme.primaryButton("Crear contraseña");
    private final CardLayout steps = new CardLayout();
    /** Mide solo el paso visible, para que la ventana no deje espacio sobrante. */
    private final JPanel pages = new JPanel(steps) {
        @Override public Dimension getPreferredSize() {
            for (Component card : getComponents()) {
                if (card.isVisible()) return card.getPreferredSize();
            }
            return super.getPreferredSize();
        }
    };

    public RecoverPasswordDialog(JFrame owner, ApiClient client, String knownEmail) {
        super(owner, "Recuperar contraseña", true);
        this.client = client;
        email.setText(knownEmail);

        JPanel header = column(Theme.MINT);
        header.setBorder(BorderFactory.createEmptyBorder(20, 32, 20, 32));
        add(header, step, 4);
        add(header, Theme.label("Recuperar contraseña", Theme.TITLE.deriveFont(24f), Theme.TEXT), 0);

        JPanel request = page("Escribe tu correo y te enviaremos un enlace para crear una contraseña nueva.");
        field(request, "Correo electrónico", email);
        actions(request, send, "Ya tengo un enlace", () -> open(RESET, send, save));

        JPanel reset = page("Pega el enlace o el código que llegó a tu correo y elige tu contraseña nueva.");
        field(reset, "Enlace o código", link);
        field(reset, "Contraseña nueva (mínimo 8, con letras y números)", password);
        field(reset, "Confirmar contraseña", confirmation);
        actions(reset, save, "Pedir otro enlace", () -> open(REQUEST, save, send));

        pages.setBackground(Theme.CARD);
        pages.add(request, REQUEST);
        pages.add(reset, RESET);

        message.setBorder(BorderFactory.createEmptyBorder(0, 32, 18, 32));
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.CARD);
        content.add(header, BorderLayout.NORTH);
        content.add(pages, BorderLayout.CENTER);
        content.add(message, BorderLayout.SOUTH);
        setContentPane(content);

        send.addActionListener(event -> requestLink());
        save.addActionListener(event -> reset());
        getRootPane().registerKeyboardAction(event -> dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setResizable(false);
        open(REQUEST, save, send);
        pack();
        setLocationRelativeTo(owner);
    }

    /** Acepta el enlace completo del correo o solo el código que va después de "token=". */
    static String extractToken(String text) {
        String value = text.trim();
        int start = value.indexOf("token=");
        if (start < 0) return value;
        String token = value.substring(start + "token=".length()).split("[&#\\s]", 2)[0];
        try { return URLDecoder.decode(token, StandardCharsets.UTF_8); }
        catch (IllegalArgumentException error) { return token; }
    }

    private void open(String name, JButton previous, JButton primary) {
        steps.show(pages, name);
        step.setText(name.equals(REQUEST) ? "PASO 1 DE 2" : "PASO 2 DE 2");
        getRootPane().setDefaultButton(primary);
        message.setText(" ");
        pack();
    }

    private static JPanel column(Color background) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(background);
        return panel;
    }

    private static JPanel page(String explanation) {
        JPanel panel = column(Theme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 32, 10, 32));
        add(panel, Theme.label("<html><body style='width:" + (WIDTH - 110) + "px'>" + explanation + "</body></html>",
                Theme.BODY, Theme.TEXT_2), 18);
        return panel;
    }

    private static void add(JPanel panel, JComponent component, int gap) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
        panel.add(Box.createVerticalStrut(gap));
    }

    private static void field(JPanel panel, String text, JTextField input) {
        JLabel label = Theme.label(text, Theme.BODY.deriveFont(Font.BOLD, 14f), Theme.TEXT_2);
        label.setLabelFor(input);
        add(panel, label, 6);
        input.setFont(Theme.BODY);
        input.setOpaque(false);
        input.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JPanel box = Theme.roundedPanel(Theme.BACKGROUND, Theme.LINE, 16, 2);
        box.setLayout(new BorderLayout());
        box.add(input);
        if (input instanceof JPasswordField secret) {
            box.add(LoginFrame.EyeToggleButton.forField(secret), BorderLayout.EAST);
        }
        box.setPreferredSize(new Dimension(WIDTH, 44));
        box.setMaximumSize(new Dimension(WIDTH, 44));
        add(panel, box, 14);
    }

    private static void actions(JPanel panel, JButton primary, String alternative, Runnable other) {
        primary.setMaximumSize(new Dimension(WIDTH, 46));
        primary.setPreferredSize(new Dimension(WIDTH, 46));
        add(panel, primary, 6);
        JButton change = new JButton(alternative);
        change.setFont(Theme.BODY.deriveFont(Font.BOLD, 13f));
        change.setForeground(Theme.TEAL);
        change.setContentAreaFilled(false);
        change.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        change.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        change.addActionListener(event -> other.run());
        add(panel, change, 0);
    }

    private void requestLink() {
        String value = email.getText().trim();
        if (!value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            show("Escribe un correo válido.", Theme.DANGER);
            return;
        }
        send.setEnabled(false);
        Theme.runAsync(() -> client.forgotPassword(value), response -> {
            send.setEnabled(true);
            open(RESET, send, save);
            show(response, Theme.TEAL);
        }, failure -> {
            send.setEnabled(true);
            show(failure, Theme.DANGER);
        });
    }

    private void reset() {
        String token = extractToken(link.getText());
        String value = new String(password.getPassword());
        Optional<String> error = token.length() < 10
                ? Optional.of("Pega el enlace o el código que llegó a tu correo.")
                : PasswordDialog.validateNew(value, new String(confirmation.getPassword()));
        if (error.isPresent()) {
            show(error.get(), Theme.DANGER);
            return;
        }
        save.setEnabled(false);
        Theme.runAsync(() -> client.resetPassword(token, value), response -> {
            dispose();
            JOptionPane.showMessageDialog(getOwner(), response);
        }, failure -> {
            save.setEnabled(true);
            show(failure, Theme.DANGER);
        });
    }

    private void show(String text, Color color) {
        message.setForeground(color);
        message.setText("<html><body style='width:" + (WIDTH - 110) + "px'>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
        pack();
    }
}
