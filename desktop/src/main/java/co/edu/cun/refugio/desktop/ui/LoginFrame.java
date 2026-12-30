package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import co.edu.cun.refugio.desktop.api.ApiException;
import co.edu.cun.refugio.desktop.api.SessionStore;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Map;

/** Inicio de sesión del módulo de escritorio (solo rol administrador/orientador). */
public final class LoginFrame extends JFrame {

    private final JTextField serverField = new JTextField(SessionStore.loadServer().orElse("http://localhost:8000"));
    private final JTextField emailField = new RoundedTextField();
    private final JPasswordField passwordField = new RoundedPasswordField();
    private final JLabel errorLabel = Theme.label(" ", Theme.BODY, Theme.DANGER);
    private final JButton loginButton = Theme.primaryButton("Iniciar sesión");
    private final java.awt.CardLayout screens = new java.awt.CardLayout();
    private final JPanel content = new JPanel(screens);
    private final EntryLoader entryProgress = new EntryLoader();
    private final JLabel entryMessage = Theme.label("Estamos entrando a tu espacio…", Theme.SUBTITLE, Theme.TEXT);
    private MainFrame mainFrame;

    private ApiClient createClient() {
        ApiClient client = new ApiClient(serverField.getText().trim());
        client.onSessionExpired(cleared -> javax.swing.SwingUtilities.invokeLater(() -> {
            if (mainFrame != null) { mainFrame.dispose(); mainFrame = null; }
            showLoginForm();
            passwordField.setText("");
            String message = "Tu sesión se cerró porque cambiaste tu contraseña o correo en otro dispositivo, o porque venció. Inicia sesión de nuevo.";
            if (!cleared) message += " Windows no permitió borrar el registro local de la sesión.";
            onError(message);
            setVisible(true);
        }));
        return client;
    }

    public LoginFrame() {
        super("Refugio · Escritorio");
        Theme.applyWindowIcon(this);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(Theme.ADMIN_WINDOW_WIDTH, Theme.ADMIN_WINDOW_HEIGHT));
        setSize(Theme.ADMIN_WINDOW_WIDTH, Theme.ADMIN_WINDOW_INITIAL_HEIGHT);
        content.add(buildEntryScreen(), "loading");
        content.add(buildScreen(), "login");
        setContentPane(content);
        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(event -> login());
        setLocationRelativeTo(null);
    }

    private JPanel buildEntryScreen() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Theme.BACKGROUND);
        JPanel card = Theme.roundedPanel(Theme.CARD, Theme.LINE, 28, 38);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel brand = Theme.label("Refugio", Theme.TITLE.deriveFont(30f), Theme.TEXT);
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);
        entryMessage.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel detail = Theme.label("Estamos comprobando tu acceso. Espera un momento.", Theme.BODY, Theme.TEXT_2);
        detail.setAlignmentX(Component.CENTER_ALIGNMENT);
        entryProgress.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(entryProgress);
        card.add(javax.swing.Box.createVerticalStrut(18));
        card.add(brand);
        card.add(javax.swing.Box.createVerticalStrut(14));
        card.add(entryMessage);
        card.add(javax.swing.Box.createVerticalStrut(8));
        card.add(detail);
        page.add(card);
        return page;
    }

    private void showEntryProgress() {
        loginButton.setEnabled(false);
        getRootPane().setDefaultButton(null);
        entryProgress.setRunning(true);
        screens.show(content, "loading");
    }

    private void showLoginForm() {
        entryProgress.setRunning(false);
        screens.show(content, "login");
        getRootPane().setDefaultButton(loginButton);
        loginButton.setEnabled(true);
    }

    private JPanel buildScreen() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(welcomePanel(), BorderLayout.WEST);
        JPanel formArea = new JPanel(new GridBagLayout());
        formArea.setBackground(Theme.BACKGROUND);
        JPanel formShadow = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth() - 40;
                int height = getHeight() - 44;
                for (int spread = 10; spread >= 1; spread--) {
                    g.setColor(new Color(30, 41, 59, 2));
                    g.fillRoundRect(20 - spread, 22 - spread, width + spread * 2,
                            height + spread * 2, 36 + spread, 36 + spread);
                }
                g.dispose();
            }
        };
        formShadow.setOpaque(false);
        formShadow.setBorder(BorderFactory.createEmptyBorder(16, 20, 28, 20));
        formShadow.add(buildForm(), BorderLayout.CENTER);
        formArea.add(formShadow);
        root.add(formArea, BorderLayout.CENTER);
        return root;
    }

    private JPanel welcomePanel() {
        JPanel welcome = new JPanel(new GridBagLayout());
        // Tinte suave del verde de marca #07A094, para acompañar la ilustración.
        welcome.setBackground(new Color(0xB3E2DB));
        welcome.setPreferredSize(new Dimension(500, 0));
        welcome.setBorder(BorderFactory.createEmptyBorder(36, 42, 36, 42));
        JPanel visual = new JPanel();
        visual.setOpaque(false);
        visual.setLayout(new BoxLayout(visual, BoxLayout.Y_AXIS));
        JLabel brand = appLogo();
        brand.setAlignmentX(Component.CENTER_ALIGNMENT);
        visual.add(brand);
        visual.add(javax.swing.Box.createVerticalStrut(16));
        JLabel illustration = wellbeingIllustration();
        illustration.setAlignmentX(Component.CENTER_ALIGNMENT);
        visual.add(illustration);
        welcome.add(visual);
        return welcome;
    }

    private static JLabel wellbeingIllustration() {
        java.net.URL imageUrl = LoginFrame.class.getResource("/images/login-wellbeing.png");
        if (imageUrl == null) {
            return Theme.label("Ilustración no disponible", Theme.BODY, Theme.MUTED);
        }
        Image original = new ImageIcon(imageUrl).getImage();
        Image scaled = original.getScaledInstance(370, 336, Image.SCALE_SMOOTH);
        JLabel illustration = new JLabel(new ImageIcon(scaled));
        illustration.setHorizontalAlignment(JLabel.CENTER);
        illustration.setVerticalAlignment(JLabel.CENTER);
        return illustration;
    }

    private static JLabel appLogo() {
        java.net.URL resource = LoginFrame.class.getResource("/images/refugio-logo-transparente.png");
        if (resource == null) return Theme.label("Refugio", Theme.TITLE, Theme.TEAL);
        ImageIcon original = new ImageIcon(resource);
        int width = 290;
        int height = Math.max(1, (int) Math.round(width * original.getIconHeight() / (double) original.getIconWidth()));
        JLabel logo = new JLabel(new ImageIcon(original.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH)));
        logo.getAccessibleContext().setAccessibleName("Refugio");
        return logo;
    }

    private JPanel buildForm() {
        JPanel form = Theme.roundedPanel(Theme.CARD, Theme.LINE, 36, 24);
        form.setLayout(new GridBagLayout());
        form.setPreferredSize(new Dimension(430, 510));
        JLabel title = Theme.label("Bienvenido de nuevo", Theme.TITLE.deriveFont(30f), Theme.TEXT);
        JLabel subtitle = Theme.label("Inicia sesión para acceder al panel administrativo.", Theme.BODY, Theme.MUTED);
        JLabel emailLabel = Theme.label("Correo electrónico", Theme.BODY, Theme.TEXT);
        emailLabel.setLabelFor(emailField);
        JLabel passwordLabel = Theme.label("Contraseña", Theme.BODY, Theme.TEXT);
        passwordLabel.setLabelFor(passwordField);
        emailField.setFont(Theme.BODY);
        addFormRow(form, title, 0, 0, 10);
        addFormRow(form, subtitle, 1, 0, 28);
        addFormRow(form, emailLabel, 2, 0, 7);
        addFormRow(form, emailField, 3, 48, 18);
        addFormRow(form, passwordLabel, 4, 0, 7);
        addFormRow(form, passwordInput(), 5, 48, 8);
        addFormRow(form, errorLabel, 6, 24, 8);
        addFormRow(form, loginButton, 7, 48, 8);
        addFormRow(form, accessLinks(), 8, 28, 8);
        addFormRow(form, legalLinks(), 9, 32, 0);
        return form;
    }

    private static void addFormRow(JPanel form, Component component, int row, int height, int bottom) {
        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        constraints.insets = new java.awt.Insets(0, 0, bottom, 0);
        if (height > 0) {
            component.setPreferredSize(new Dimension(360, height));
        }
        if (row < 2 && component instanceof JLabel label) {
            label.setHorizontalAlignment(JLabel.CENTER);
        }
        form.add(component, constraints);
    }

    private JPanel passwordInput() {
        JPanel row = new RoundedInputPanel(new BorderLayout(2, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        passwordField.setFont(Theme.BODY);
        row.add(passwordField, BorderLayout.CENTER);
        JButton toggle = new EyeToggleButton();
        toggle.setToolTipText("Mostrar contraseña");
        toggle.addActionListener(event -> togglePassword(toggle));
        row.add(toggle, BorderLayout.EAST);
        return row;
    }

    private void togglePassword(JButton toggle) {
        boolean hidden = passwordField.getEchoChar() != (char) 0;
        passwordField.setEchoChar(hidden ? (char) 0 : '•');
        ((EyeToggleButton) toggle).setPasswordVisible(hidden);
        toggle.setToolTipText(hidden ? "Ocultar contraseña" : "Mostrar contraseña");
    }

    private static void addField(JPanel form, String text, JComponent field) {
        addField(form, text, field, field);
    }

    private static void addField(JPanel form, String text, JComponent field, Component focusTarget) {
        JLabel label = Theme.label(text, Theme.BODY, Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(Theme.BODY);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        if (field instanceof JTextField input && !(input instanceof RoundedTextField)) {
            input.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.LINE, 1, true), BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        }
        label.setLabelFor(focusTarget);
        form.add(label);
        form.add(spacer(6));
        form.add(field);
        form.add(spacer(18));
    }

    private static Component spacer(int height) {
        JPanel spacer = new JPanel();
        spacer.setOpaque(false);
        spacer.setMaximumSize(new Dimension(1, height));
        spacer.setAlignmentX(Component.LEFT_ALIGNMENT);
        return spacer;
    }

    private JPanel accessLinks() {
        JButton forgot = legalButton("¿Olvidaste tu contraseña?");
        JButton server = legalButton("Servidor");
        forgot.addActionListener(event -> recoverPassword());
        server.setToolTipText(serverField.getText());
        server.addActionListener(event -> chooseServer(server));
        JPanel links = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        links.setOpaque(false);
        links.add(forgot);
        links.add(Theme.label("  ·  ", Theme.BODY, Theme.MUTED));
        links.add(server);
        return links;
    }

    private void recoverPassword() {
        new RecoverPasswordDialog(this, createClient(), emailField.getText().trim()).setVisible(true);
    }

    private void chooseServer(JButton link) {
        Object value = javax.swing.JOptionPane.showInputDialog(this, "Dirección de la API de Refugio:",
                "Servidor", javax.swing.JOptionPane.PLAIN_MESSAGE, null, null, serverField.getText());
        if (value == null) return;
        String url = value.toString().trim();
        if (!isServerUrl(url)) {
            Theme.showError(this, "Escribe una dirección completa, por ejemplo http://localhost:8000");
            return;
        }
        serverField.setText(url);
        link.setToolTipText(url);
    }

    static boolean isServerUrl(String url) {
        try {
            java.net.URI uri = java.net.URI.create(url);
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;
        } catch (IllegalArgumentException error) { return false; }
    }

    private JPanel legalLinks() {
        JButton terms = legalButton("Términos de uso");
        JButton privacy = legalButton("Política de privacidad");
        terms.addActionListener(event -> showLegal(LegalTexts.TERMS));
        privacy.addActionListener(event -> showLegal(LegalTexts.PRIVACY));
        JPanel links = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        links.setOpaque(false);
        links.setAlignmentX(Component.CENTER_ALIGNMENT);
        links.add(terms);
        links.add(Theme.label("  ·  ", Theme.BODY, Theme.MUTED));
        links.add(privacy);
        return links;
    }

    private static JButton legalButton(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.BODY.deriveFont(java.awt.Font.BOLD, 13f));
        button.setForeground(Theme.TEAL);
        button.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        button.setContentAreaFilled(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private void showLegal(LegalTexts.Document document) {
        new LegalDialog(this, document).setVisible(true);
    }

    private void login() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setForeground(Theme.DANGER);
            errorLabel.setText("Escribe tu correo y tu contraseña.");
            return;
        }
        ApiClient client = createClient();
        showEntryProgress();
        errorLabel.setForeground(Theme.TEAL);
        errorLabel.setText("Conectando…");
        Theme.runAsync(() -> {
            Map<String, Object> user = client.login(email, password);
            boolean saved = true;
            if ("admin".equals(user.get("role"))) {
                saved = SessionStore.clear() && SessionStore.save(client.sessionToken());
                SessionStore.saveServer(client.baseUrl());
            }
            return new Object[]{user, saved};
        }, result -> {
            @SuppressWarnings("unchecked") Map<String, Object> user = (Map<String, Object>) result[0];
            if (!(Boolean) result[1]) {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "No se pudo guardar la sesión de forma segura. Tendrás que iniciar sesión la próxima vez.");
            }
            onLoggedIn(client, user);
        }, this::onError);
    }

    public void restoreSession() {
        showEntryProgress();
        errorLabel.setForeground(Theme.TEAL);
        errorLabel.setText("Comprobando sesión…");
        ApiClient client = createClient();
        Theme.runAsync(() -> {
            java.util.Optional<String> token = SessionStore.load();
            if (token.isEmpty()) return null;
            try {
                return client.restoreSession(token.get());
            } catch (ApiException error) {
                if (error.status() == 403 && !SessionStore.clear()) {
                    throw new ApiException("La sesión expiró y no se pudo borrar su registro de Windows.", 0);
                }
                throw error;
            }
        }, user -> {
            if (user == null) {
                showLoginForm();
                errorLabel.setText(" ");
            } else {
                onLoggedIn(client, user);
            }
        }, this::onError);
    }

    private void onLoggedIn(ApiClient client, Map<String, Object> user) {
        loginButton.setEnabled(true);
        passwordField.setText("");
        if (!"admin".equals(user.get("role"))) {
            Theme.runAsync(() -> { client.logout(); return true; }, result ->
                    onError("Este módulo es solo para administradores."), this::onError);
            return;
        }
        mainFrame = new MainFrame(client, (String) user.get("name"), this);
        mainFrame.showWithTransition();
        setVisible(false);
        showLoginForm();
        errorLabel.setText(" ");
    }

    private void onError(String message) {
        showLoginForm();
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setText("<html>" + message.replace("<", "&lt;") + "</html>");
    }

    private static final class RoundedTextField extends JTextField {
        RoundedTextField() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintInputBackground(graphics, this, getWidth(), getHeight());
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedPasswordField extends JPasswordField {
        RoundedPasswordField() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 8));
        }
    }

    private static final class RoundedInputPanel extends JPanel {
        RoundedInputPanel(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            paintInputBackground(graphics, this, getWidth(), getHeight());
            super.paintComponent(graphics);
        }
    }

    private static void paintInputBackground(Graphics graphics, Component component, int width, int height) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xF1F5F9));
        g.fillRoundRect(0, 0, width - 1, height - 1, 18, 18);
        g.setColor(component.isFocusOwner() ? Theme.TEAL : Theme.LINE);
        g.drawRoundRect(0, 0, width - 1, height - 1, 18, 18);
        g.dispose();
    }

    /** Ojo para mostrar u ocultar una contraseña; lo usan todas las ventanas con contraseña. */
    static final class EyeToggleButton extends JButton {
        private final ImageIcon openIcon = loadIcon("/images/eye.png");
        private final ImageIcon closedIcon = loadIcon("/images/eye-closed.png");

        EyeToggleButton() {
            setPreferredSize(new Dimension(48, 48));
            setContentAreaFilled(false);
            setBorder(BorderFactory.createEmptyBorder());
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Mostrar contraseña");
            getAccessibleContext().setAccessibleName("Mostrar contraseña");
            setPasswordVisible(false);
        }

        static EyeToggleButton forField(JPasswordField field) {
            EyeToggleButton toggle = new EyeToggleButton();
            char echo = field.getEchoChar();
            toggle.addActionListener(event -> {
                boolean show = field.getEchoChar() != (char) 0;
                field.setEchoChar(show ? (char) 0 : echo);
                toggle.setPasswordVisible(show);
                toggle.setToolTipText(show ? "Ocultar contraseña" : "Mostrar contraseña");
            });
            return toggle;
        }

        void setPasswordVisible(boolean visible) {
            setIcon(visible ? openIcon : closedIcon);
            getAccessibleContext().setAccessibleName(visible ? "Ocultar contraseña" : "Mostrar contraseña");
        }

        private static ImageIcon loadIcon(String path) {
            java.net.URL resource = LoginFrame.class.getResource(path);
            if (resource == null) {
                return null;
            }
            Image image = new ImageIcon(resource).getImage().getScaledInstance(22, 22, Image.SCALE_SMOOTH);
            return new ImageIcon(image);
        }
    }

}
