package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import co.edu.cun.refugio.desktop.model.Exercise;
import co.edu.cun.refugio.desktop.model.Stats;
import co.edu.cun.refugio.desktop.report.CsvExporter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.WindowConstants;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Ventana principal: indicadores, catálogo y exportación de reportes. */
public final class MainFrame extends JFrame {

    private final ApiClient client;
    private final JFrame loginFrame;
    private final StatsPanel statsPanel = new StatsPanel();
    private final ExercisesPanel exercisesPanel;
    private final UsersPanel usersPanel;
    private final ProfilePanel profilePanel;
    private final JTabbedPane tabs = new JTabbedPane();
    private JButton profileButton;
    private JLabel profileName;
    private final JLabel status = Theme.label(" ", Theme.BODY.deriveFont(java.awt.Font.BOLD), Theme.TEXT_2);
    private JButton reloadButton;
    private Stats lastStats;
    private int refreshVersion;
    private int pendingLoads;
    private boolean loadFailed;
    private boolean exporting;

    public MainFrame(ApiClient client, String userName, JFrame loginFrame) {
        super("Refugio · Panel de orientación");
        Theme.applyWindowIcon(this);
        this.client = client;
        this.loginFrame = loginFrame;
        this.exercisesPanel = new ExercisesPanel(client, this, this::refresh);
        this.usersPanel = new UsersPanel(client, this, this::refresh);
        this.profilePanel = new ProfilePanel(client, this::updateProfileButton);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(Theme.ADMIN_WINDOW_WIDTH, Theme.ADMIN_WINDOW_HEIGHT));
        setSize(Theme.ADMIN_WINDOW_WIDTH, Theme.ADMIN_WINDOW_INITIAL_HEIGHT);
        tabs.setFont(Theme.BODY.deriveFont(java.awt.Font.BOLD, 14f));
        tabs.setBackground(Theme.BACKGROUND);
        tabs.setForeground(Theme.TEXT_2);
        tabs.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent event) {
                int cursor = tabs.indexAtLocation(event.getX(), event.getY()) >= 0
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR;
                tabs.setCursor(Cursor.getPredefinedCursor(cursor));
            }
        });
        tabs.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(java.awt.event.MouseEvent event) {
                tabs.setCursor(Cursor.getDefaultCursor());
            }
        });
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 20, 0, 20));
        styleTabs(tabs);
        JScrollPane dashboardScroll = new JScrollPane(statsPanel);
        dashboardScroll.setBorder(null);
        dashboardScroll.getViewport().setBackground(Theme.BACKGROUND);
        dashboardScroll.getVerticalScrollBar().setUnitIncrement(16);
        dashboardScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        tabs.addTab("Indicadores", dashboardScroll);
        tabs.addTab("Ejercicios", pageScroll(exercisesPanel));
        tabs.addTab("Usuarios", pageScroll(usersPanel));
        JScrollPane profileScroll = new JScrollPane(profilePanel);
        profileScroll.setBorder(null);
        profileScroll.getViewport().setBackground(Theme.BACKGROUND);
        profileScroll.getVerticalScrollBar().setUnitIncrement(16);
        profileScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        tabs.addTab("Mi perfil", profileScroll);
        updateTabColors(tabs);
        tabs.addChangeListener(event -> updateTabColors(tabs));
        setLayout(new BorderLayout());
        add(header(userName), BorderLayout.NORTH);
        add(navigationWithActions(), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        status.setHorizontalAlignment(JLabel.RIGHT);
        status.setBorder(BorderFactory.createEmptyBorder(6, 24, 10, 24));
        setLocationRelativeTo(null);
        refresh();
    }

    private static JScrollPane pageScroll(JPanel page) {
        ScrollablePage wrapper = new ScrollablePage();
        wrapper.add(page, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private static final class ScrollablePage extends JPanel implements javax.swing.Scrollable {
        ScrollablePage() { super(new BorderLayout()); setBackground(Theme.BACKGROUND); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle area, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle area, int orientation, int direction) { return Math.max(24, area.height - 24); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private JPanel header(String userName) {
        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setBackground(Theme.CARD);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(8, 30, 8, 30)));
        java.net.URL logoImage = MainFrame.class.getResource("/images/refugio-logo-transparente.png");
        JLabel logo = Theme.label("Refugio", Theme.SUBTITLE, Theme.TEAL);
        if (logoImage != null) {
            ImageIcon original = new ImageIcon(logoImage);
            int width = 140;
            int height = Math.max(1, (int) Math.round(width * original.getIconHeight() / (double) original.getIconWidth()));
            logo.setIcon(new ImageIcon(original.getImage().getScaledInstance(width, height, java.awt.Image.SCALE_SMOOTH)));
            logo.setText("");
        }
        logo.getAccessibleContext().setAccessibleName("Refugio");
        JPanel logoArea = new JPanel(new java.awt.GridBagLayout());
        logoArea.setOpaque(false);
        java.awt.GridBagConstraints left = new java.awt.GridBagConstraints();
        left.weightx = 1;
        left.anchor = java.awt.GridBagConstraints.WEST;
        logoArea.add(logo, left);
        profileButton = new ProfileButton();
        profileName = Theme.label("", Theme.BODY.deriveFont(java.awt.Font.BOLD, 13f), Theme.TEXT);
        updateProfileButton(userName);
        profileButton.addActionListener(event -> tabs.setSelectedIndex(tabs.indexOfTab("Mi perfil")));
        JPanel profileText = new JPanel();
        profileText.setOpaque(false);
        profileText.setLayout(new javax.swing.BoxLayout(profileText, javax.swing.BoxLayout.Y_AXIS));
        profileText.add(profileName);
        profileText.add(Theme.label("Administrador", Theme.BODY.deriveFont(12f), Theme.TEXT_2));
        JPanel profileArea = new JPanel(new java.awt.GridBagLayout());
        profileArea.setOpaque(false);
        java.awt.GridBagConstraints right = new java.awt.GridBagConstraints();
        right.weightx = 1;
        right.anchor = java.awt.GridBagConstraints.EAST;
        JPanel profileContent = new JPanel(new BorderLayout(10, 0));
        profileContent.setOpaque(false);
        profileContent.add(profileButton, BorderLayout.WEST);
        profileContent.add(profileText, BorderLayout.CENTER);
        javax.swing.JMenuBar menuBar = new javax.swing.JMenuBar();
        javax.swing.JMenu account = new javax.swing.JMenu("Cuenta");
        javax.swing.JMenuItem password = new javax.swing.JMenuItem("Cambiar contraseña");
        password.addActionListener(event -> new PasswordDialog(this, client).setVisible(true));
        account.add(password);
        menuBar.add(account);
        setJMenuBar(menuBar);
        JButton logout = Theme.actionButton("Cerrar sesión", new java.awt.Color(0xF2B6BD), Theme.DANGER);
        java.net.URL logoutImage = MainFrame.class.getResource("/images/logout.png");
        if (logoutImage != null) {
            java.awt.Image icon = new ImageIcon(logoutImage).getImage().getScaledInstance(20, 20, java.awt.Image.SCALE_SMOOTH);
            logout.setIcon(new ImageIcon(icon));
            logout.setText("");
        }
        logout.setToolTipText("Cerrar sesión");
        logout.getAccessibleContext().setAccessibleName("Cerrar sesión");
        logout.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 11));
        logout.addActionListener(event -> logout());
        profileContent.add(logout, BorderLayout.EAST);
        profileArea.add(profileContent, right);
        header.add(logoArea, BorderLayout.WEST);
        header.add(profileArea, BorderLayout.EAST);
        return header;
    }

    private JPanel actionButtons() {
        JButton reload = Theme.actionButton("Actualizar", new java.awt.Color(0xA8DCD4), Theme.TEAL);
        reloadButton = reload;
        java.net.URL reloadImage = MainFrame.class.getResource("/images/reload.png");
        if (reloadImage != null) {
            java.awt.Image icon = new ImageIcon(reloadImage).getImage().getScaledInstance(20, 20, java.awt.Image.SCALE_SMOOTH);
            reload.setIcon(new ImageIcon(icon));
            reload.setText("");
        }
        reload.setToolTipText("Actualizar datos");
        reload.getAccessibleContext().setAccessibleName("Actualizar datos");
        JButton export = Theme.primaryButton("Exportar");
        export.setToolTipText("Descargar un archivo CSV con indicadores agregados y catálogo de ejercicios.");
        reload.addActionListener(event -> refresh());
        export.addActionListener(event -> exportReport());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        actions.setOpaque(false);
        actions.add(reload);
        actions.add(export);
        for (JButton action : new JButton[]{reload, export}) {
            action.setFont(Theme.BODY.deriveFont(java.awt.Font.BOLD, 13f));
            action.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        }
        return actions;
    }

    private javax.swing.JLayeredPane navigationWithActions() {
        JPanel actions = actionButtons();
        javax.swing.JLayeredPane layer = new javax.swing.JLayeredPane() {
            @Override public void doLayout() {
                tabs.setBounds(0, 0, getWidth(), getHeight());
                Dimension size = actions.getPreferredSize();
                actions.setBounds(Math.max(0, getWidth() - size.width - 24), 8, size.width, size.height);
            }
            @Override public Dimension getPreferredSize() { return tabs.getPreferredSize(); }
            @Override public Dimension getMinimumSize() { return tabs.getMinimumSize(); }
        };
        layer.add(tabs, javax.swing.JLayeredPane.DEFAULT_LAYER);
        layer.add(actions, javax.swing.JLayeredPane.PALETTE_LAYER);
        return layer;
    }

    private void updateProfileButton(String name) {
        if (profileButton == null) return;
        String display = name == null ? "" : name.trim();
        if (display.isEmpty()) display = "Administrador";
        String initial = new String(Character.toChars(display.codePointAt(0))).toUpperCase(java.util.Locale.ROOT);
        profileButton.setText(initial);
        if (profileName != null) {
            profileName.setText(display);
            profileName.setToolTipText(display);
        }
        profileButton.setToolTipText(display);
        profileButton.getAccessibleContext().setAccessibleName("Abrir perfil de " + display);
    }

    private static final class ProfileButton extends JButton {
        ProfileButton() {
            setPreferredSize(new Dimension(42, 42));
            setFont(Theme.SUBTITLE);
            setForeground(Theme.TEAL);
            setContentAreaFilled(false);
            setBorder(BorderFactory.createEmptyBorder());
            setMargin(new Insets(0, 0, 0, 0));
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getModel().isRollover() ? new java.awt.Color(0xC4E9E4) : Theme.MINT);
            g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            if (hasFocus()) { g.setColor(Theme.TEAL); g.drawOval(1, 1, getWidth() - 3, getHeight() - 3); }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Descubre suavemente el panel sin depender de la transparencia de la ventana. */
    public void showWithTransition() {
        final long start = System.nanoTime();
        JPanel overlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                float progress = Math.min(1f, (System.nanoTime() - start) / 220_000_000f);
                g.setComposite(java.awt.AlphaComposite.SrcOver.derive(1f - progress));
                g.setColor(Theme.BACKGROUND);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
        overlay.setOpaque(false);
        setGlassPane(overlay);
        overlay.setVisible(true);
        setVisible(true);
        javax.swing.Timer timer = new javax.swing.Timer(16, null);
        timer.addActionListener(event -> {
            if (System.nanoTime() - start >= 220_000_000L || !isDisplayable()) {
                timer.stop();
                overlay.setVisible(false);
            } else {
                overlay.repaint();
            }
        });
        timer.start();
    }

    private static void styleTabs(JTabbedPane tabs) {
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected Insets getTabInsets(int placement, int index) {
                return new Insets(9, 18, 9, 18);
            }

            @Override
            protected void paintTabBackground(Graphics graphics, int placement, int index, int x, int y,
                                              int width, int height, boolean selected) {
                Graphics2D graphic = (Graphics2D) graphics.create();
                graphic.setColor(Theme.BACKGROUND);
                graphic.fillRect(x, y, width, height);
                if (selected) {
                    graphic.setColor(Theme.MINT);
                    graphic.fillRect(x + 4, y + 3, width - 8, height - 7);
                    graphic.setColor(Theme.TEAL);
                    graphic.fillRect(x + 14, y + height - 4, Math.max(0, width - 28), 3);
                }
                graphic.dispose();
            }

            @Override
            protected void paintTabBorder(Graphics graphics, int placement, int index, int x, int y,
                                          int width, int height, boolean selected) {
                // El fondo redondeado ya incluye el borde necesario.
            }

            @Override
            protected void paintFocusIndicator(Graphics graphics, int placement, java.awt.Rectangle[] rectangles,
                                               int index, java.awt.Rectangle iconRect,
                                               java.awt.Rectangle textRect, boolean selected) {
                if (tabs.hasFocus() && selected) {
                    java.awt.Rectangle bounds = rectangles[index];
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setColor(Theme.TEAL);
                    g.drawRect(bounds.x + 4, bounds.y + 3, bounds.width - 9, bounds.height - 7);
                    g.dispose();
                }
            }

            @Override
            protected void paintContentBorder(Graphics graphics, int placement, int selectedIndex) {
                // Las vistas ya tienen su propio espaciado y fondo.
            }
        });
    }

    private static void updateTabColors(JTabbedPane tabs) {
        for (int index = 0; index < tabs.getTabCount(); index++) {
            tabs.setForegroundAt(index, index == tabs.getSelectedIndex() ? Theme.TEAL : Theme.TEXT_2);
        }
    }

    private void refresh() {
        int version = ++refreshVersion;
        pendingLoads = 3;
        loadFailed = false;
        reloadButton.setEnabled(false);
        status.setForeground(Theme.TEAL);
        status.setText("Actualizando indicadores y catálogo…");
        Theme.runAsync(() -> Stats.fromJson(client.getObject("/api/admin/stats")), stats -> {
            if (version != refreshVersion || !isDisplayable()) return;
            lastStats = stats; statsPanel.show(stats); finishLoad(version, null);
        }, message -> finishLoad(version, message));
        Theme.runAsync(() -> client.getList("/api/exercises?include_inactive=true").stream()
                .map(item -> Exercise.fromJson((Map<?, ?>) item)).toList(), exercises -> {
            if (version != refreshVersion || !isDisplayable()) return;
            exercisesPanel.show(exercises); finishLoad(version, null);
        }, message -> finishLoad(version, message));
        int profileRevision = profilePanel.revision();
        Theme.runAsync(() -> client.getObject("/api/auth/me"), profile -> {
            if (version != refreshVersion || !isDisplayable()) return;
            profilePanel.showProfile(profile, profileRevision); finishLoad(version, null);
        }, message -> finishLoad(version, message));
        usersPanel.reload();
    }

    private void finishLoad(int version, String error) {
        if (version != refreshVersion || !isDisplayable()) return;
        if (error != null) {
            loadFailed = true;
            status.setForeground(Theme.DANGER);
            status.setText("Actualización parcial: " + error);
        }
        if (--pendingLoads == 0) {
            reloadButton.setEnabled(true);
            if (!loadFailed) {
                status.setForeground(Theme.TEXT_2);
                status.setText("Datos actualizados · " + exercisesPanel.exercises().size() + " ejercicios en el catálogo");
            }
        }
    }

    private void exportReport() {
        if (exporting) return;
        if (lastStats == null) {
            Theme.showError(this, "Primero carga los datos.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("reporte-refugio.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.nio.file.Path file = chooser.getSelectedFile().toPath();
        Stats snapshot = lastStats;
        List<Exercise> exercises = exercisesPanel.exercises();
        exporting = true;
        Theme.runAsync(() -> {
            try { CsvExporter.save(file, snapshot, exercises); return file; }
            catch (IOException error) { throw new java.io.UncheckedIOException(error); }
        }, saved -> {
            exporting = false;
            if (isDisplayable()) JOptionPane.showMessageDialog(this, "Reporte guardado en:\n" + saved);
        }, message -> { exporting = false; if (isDisplayable()) Theme.showError(this, "No se pudo guardar el reporte: " + message); });
    }

    private void logout() {
        Theme.runAsync(() -> { client.logout(); return true; }, result -> {
            ++refreshVersion;
            dispose();
            loginFrame.setVisible(true);
        }, message -> Theme.showError(this, message));
    }
}
