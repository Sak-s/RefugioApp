package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Map;
import java.util.function.Consumer;

/** Edición de los datos personales del usuario autenticado. */
public final class ProfilePanel extends JPanel implements javax.swing.Scrollable {
    private final ApiClient client;
    private final Consumer<String> onNameChange;
    private final JTextField name = new JTextField();
    private final JTextField email = new JTextField();
    private final JButton save = Theme.primaryButton("Guardar cambios");
    private final JLabel role = Theme.label("Administrador", Theme.SUBTITLE, Theme.TEXT);
    private String savedName = "";
    private String savedEmail = "";
    private boolean loaded;
    private boolean saving;
    private int revision;

    public ProfilePanel(ApiClient client, Consumer<String> onNameChange) {
        super(new BorderLayout(0, 18));
        this.client = client;
        this.onNameChange = onNameChange;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        JPanel banner = Theme.roundedPanel(Theme.NAVY, null, 24, 22);
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.add(Theme.label("TU CUENTA", Theme.OVERLINE, Theme.MINT));
        banner.add(Box.createVerticalStrut(5));
        banner.add(Theme.label("Mi perfil", Theme.TITLE.deriveFont(28f), Color.WHITE));
        banner.add(Box.createVerticalStrut(4));
        banner.add(Theme.label("Consulta y actualiza tus datos personales.", Theme.BODY, new Color(0xCBD5E1)));
        add(banner, BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridBagLayout());
        cards.setOpaque(false);
        GridBagConstraints position = new GridBagConstraints();
        position.gridx = 0; position.gridy = 0; position.weightx = 1; position.fill = GridBagConstraints.HORIZONTAL;
        position.anchor = GridBagConstraints.NORTHWEST; position.insets = new Insets(0, 0, 0, 14);
        cards.add(infoCard(), position);
        position.gridx = 1; position.weightx = 0.6; position.insets = new Insets(0, 0, 0, 0);
        cards.add(roleCard(), position);
        position.gridy = 1; position.weighty = 1;
        cards.add(Box.createVerticalGlue(), position);
        add(cards, BorderLayout.CENTER);
        save.addActionListener(event -> save());
    }

    private JPanel infoCard() {
        JPanel card = Theme.roundedPanel(Theme.CARD, Theme.CARD_LINE, 20, 22);
        card.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);
        card.add(Theme.label("Información personal", Theme.SUBTITLE, Theme.TEXT), c);
        addField(card, c, "Nombre", name);
        addField(card, c, "Correo electrónico", email);
        c.gridy++; c.insets = new Insets(6, 0, 0, 0); c.fill = GridBagConstraints.NONE; c.anchor = GridBagConstraints.WEST;
        card.add(save, c);
        return card;
    }

    private static void addField(JPanel card, GridBagConstraints c, String caption, JTextField field) {
        c.gridy++; c.insets = new Insets(0, 0, 5, 0);
        JLabel label = Theme.label(caption, Theme.BODY.deriveFont(Font.BOLD), Theme.TEXT_2);
        label.setLabelFor(field); card.add(label, c);
        c.gridy++; c.insets = new Insets(0, 0, 14, 0);
        field.setFont(Theme.BODY); field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        JPanel wrapper = Theme.roundedPanel(Theme.BACKGROUND, Theme.LINE, 16, 2);
        wrapper.setLayout(new BorderLayout()); wrapper.add(field);
        wrapper.setPreferredSize(new Dimension(240, 44));
        wrapper.setMinimumSize(new Dimension(120, 44));
        card.add(wrapper, c);
    }

    private JPanel roleCard() {
        JPanel card = Theme.roundedPanel(Theme.CARD, Theme.CARD_LINE, 20, 22);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Theme.label("Acceso", Theme.SUBTITLE, Theme.TEXT));
        card.add(Box.createVerticalStrut(16)); card.add(role);
        card.add(Box.createVerticalStrut(6));
        card.add(Theme.label("Rol de la cuenta actual", Theme.BODY, Theme.TEXT_2));
        card.add(Box.createVerticalStrut(24));
        card.add(Theme.label("Seguridad", Theme.SUBTITLE, Theme.TEXT));
        card.add(Box.createVerticalStrut(6));
        card.add(Theme.label("Protege tu cuenta.", Theme.BODY, Theme.TEXT_2));
        card.add(Box.createVerticalStrut(12));
        JButton password = Theme.secondaryButton("Cambiar contraseña");
        password.addActionListener(event -> new PasswordDialog(
                (javax.swing.JFrame) javax.swing.SwingUtilities.getWindowAncestor(this), client).setVisible(true));
        card.add(password);
        return card;
    }

    public void showProfile(Map<String, Object> user) {
        if (saving || (loaded && (!name.getText().equals(savedName) || !email.getText().equals(savedEmail)))) return;
        applyProfile(user);
    }

    public int revision() { return revision; }

    public void showProfile(Map<String, Object> user, int requestRevision) {
        if (revision == requestRevision) showProfile(user);
    }

    private void applyProfile(Map<String, Object> user) {
        name.setText(String.valueOf(user.get("name")));
        email.setText(String.valueOf(user.get("email")));
        savedName = name.getText(); savedEmail = email.getText(); loaded = true;
        role.setText("admin".equals(user.get("role")) ? "Administrador" : "Usuario");
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(java.awt.Rectangle visible, int orientation, int direction) { return 16; }
    @Override public int getScrollableBlockIncrement(java.awt.Rectangle visible, int orientation, int direction) {
        return Math.max(16, visible.height - 16);
    }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    private void save() {
        String newName = name.getText().trim();
        String newEmail = email.getText().trim().toLowerCase(java.util.Locale.ROOT);
        if (newName.length() < 2 || newEmail.isEmpty()) {
            Theme.showError(this, "Escribe un nombre de al menos 2 caracteres y un correo válido.");
            return;
        }
        boolean emailChanged = !newEmail.equalsIgnoreCase(savedEmail);
        String password = emailChanged ? askPassword() : null;
        if (emailChanged && password == null) return;
        busy(true);
        revision++;
        Theme.runAsync(() -> client.patch("/api/auth/me", Map.of("name", newName)), response -> {
            @SuppressWarnings("unchecked") Map<String, Object> user = (Map<String, Object>) response;
            applyProfile(user);
            onNameChange.accept(String.valueOf(user.get("name")));
            if (emailChanged) {
                requestCode(newEmail, password);
            } else {
                busy(false);
                JOptionPane.showMessageDialog(this, "Tus datos se actualizaron correctamente.");
            }
        }, this::fail);
    }

    /** El correo no se cambia directo: la API envía un código al correo nuevo. */
    private void requestCode(String newEmail, String password) {
        Theme.runAsync(() -> client.requestEmailChange(newEmail, password), message -> {
            busy(false);
            EmailCodeDialog dialog = new EmailCodeDialog(
                    javax.swing.SwingUtilities.getWindowAncestor(this), client, message);
            dialog.setVisible(true);
            if (dialog.verified()) {
                email.setText(newEmail);
                savedEmail = newEmail;
                revision++;
            }
        }, this::fail);
    }

    private String askPassword() {
        javax.swing.JPasswordField field = new javax.swing.JPasswordField(24);
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.add(field, BorderLayout.CENTER);
        row.add(LoginFrame.EyeToggleButton.forField(field), BorderLayout.EAST);
        Object[] content = {"Para cambiar el correo, escribe tu contraseña actual:", row};
        int choice = JOptionPane.showConfirmDialog(this, content, "Cambiar correo",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        String value = new String(field.getPassword());
        return choice == JOptionPane.OK_OPTION && !value.isEmpty() ? value : null;
    }

    private void busy(boolean value) {
        saving = value;
        save.setEnabled(!value);
        name.setEditable(!value);
        email.setEditable(!value);
    }

    private void fail(String message) {
        busy(false);
        Theme.showError(this, message);
    }
}
