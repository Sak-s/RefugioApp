package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.table.JTableHeader;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.List;
import java.util.Map;

/** Gestión administrativa de cuentas; nunca presenta contenido privado. */
public final class UsersPanel extends JPanel {
    private final ApiClient client;
    private final JFrame owner;
    private final Runnable onChange;
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Nombre", "Correo", "Rol", "Acciones"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return column == 4 && !"admin".equals(getValueAt(row, 3)); }
        @Override public Class<?> getColumnClass(int column) { return column == 0 ? Long.class : String.class; }
    };
    private final JTable table = new JTable(model) {
        @Override public String getToolTipText(java.awt.event.MouseEvent event) {
            int row = rowAtPoint(event.getPoint()), column = columnAtPoint(event.getPoint());
            if (row < 0 || column < 0 || convertColumnIndexToModel(column) != 4) return null;
            if ("admin".equals(model.getValueAt(convertRowIndexToModel(row), 3))) return "Cuenta administradora protegida.";
            Rectangle cell = getCellRect(row, column, false);
            Component renderer = prepareRenderer(getCellRenderer(row, column), row, column);
            renderer.setBounds(0, 0, cell.width, cell.height);
            if (renderer instanceof Container container) {
                container.doLayout();
                Component target = SwingUtilities.getDeepestComponentAt(container, event.getX() - cell.x, event.getY() - cell.y);
                if (target instanceof JButton button) return button.getToolTipText();
            }
            return null;
        }
        @Override protected JTableHeader createDefaultTableHeader() {
            return new JTableHeader(columnModel) {
                @Override protected void processMouseEvent(java.awt.event.MouseEvent event) {
                    if (event.getID() == java.awt.event.MouseEvent.MOUSE_CLICKED && SwingUtilities.isLeftMouseButton(event)) {
                        showColumnMenu(event);
                        return;
                    }
                    super.processMouseEvent(event);
                }
            };
        }
    };
    private final JTextField search = new JTextField(24);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final String[] filters = {"", "", "", ""};
    private final JLabel count = Theme.label(" ", Theme.BODY, Theme.TEXT_2);
    private final JButton previous = Theme.secondaryButton("Anterior");
    private final JButton next = Theme.secondaryButton("Siguiente");
    private int offset;
    private int total;
    private int requestVersion;
    private String sortColumn = "name";
    private boolean descending;
    private final Timer searchDelay = new Timer(250, event -> reload());

    public UsersPanel(ApiClient client, JFrame owner, Runnable onChange) {
        super(new BorderLayout(0, 18));
        this.client = client;
        this.owner = owner;
        this.onChange = onChange;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        JPanel banner = Theme.roundedPanel(Theme.NAVY, null, 24, 22);
        banner.setLayout(new BorderLayout());
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.label("ADMINISTRACIÓN DE CUENTAS", Theme.OVERLINE, Theme.MINT));
        heading.add(Box.createVerticalStrut(5));
        heading.add(Theme.label("Usuarios", Theme.TITLE.deriveFont(28f), Color.WHITE));
        heading.add(Theme.label("Gestiona las cuentas de la comunidad.", Theme.BODY, new Color(0xCBD5E1)));
        JButton create = Theme.secondaryButton("+ Nuevo usuario");
        create.addActionListener(event -> editUser(null));
        banner.add(heading, BorderLayout.CENTER);
        JPanel createArea = new JPanel(new GridBagLayout());
        createArea.setOpaque(false);
        createArea.add(create);
        banner.add(createArea, BorderLayout.EAST);
        add(banner, BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        JPanel controls = Theme.roundedPanel(Theme.CARD, Theme.CARD_LINE, 18, 16);
        controls.setLayout(new BorderLayout(18, 0));
        JPanel searchBox = new JPanel(new BorderLayout(10, 0));
        searchBox.setOpaque(false);
        searchBox.setPreferredSize(new Dimension(480, 38));
        searchBox.add(Theme.label("Buscar", Theme.BODY.deriveFont(Font.BOLD), Theme.TEXT), BorderLayout.WEST);
        search.setFont(Theme.BODY);
        search.setOpaque(false);
        search.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JPanel searchField = Theme.roundedPanel(Theme.CARD, Theme.LINE, 18, 1);
        searchField.setLayout(new BorderLayout());
        searchField.add(search);
        searchBox.add(searchField, BorderLayout.CENTER);
        controls.add(searchBox, BorderLayout.WEST);
        controls.add(count, BorderLayout.EAST);
        content.add(controls, BorderLayout.NORTH);
        table.setFont(Theme.BODY);
        table.setToolTipText("");
        table.setRowHeight(62);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(Theme.MINT);
        table.setSelectionForeground(Theme.TEXT);
        table.setForeground(Theme.TEXT_2);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.CARD_LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        configureHeader();
        DefaultTableCellRenderer cells = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                       boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setFont(Theme.BODY.deriveFont(column == 1 ? Font.BOLD : Font.PLAIN));
                setForeground(selected ? Theme.TEXT : Theme.TEXT_2);
                setVerticalAlignment(SwingConstants.CENTER);
                setHorizontalAlignment(SwingConstants.LEFT);
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cells);
        table.setDefaultRenderer(String.class, cells);
        table.setDefaultRenderer(Long.class, cells);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        table.getColumnModel().getColumn(4).setPreferredWidth(160);
        table.getColumnModel().getColumn(4).setCellRenderer(new ActionCell());
        table.getColumnModel().getColumn(4).setCellEditor(new ActionCell());
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                int column = table.columnAtPoint(event.getPoint());
                boolean button = false;
                if (row >= 0 && column >= 0 && table.convertColumnIndexToModel(column) == 4) {
                    Rectangle bounds = table.getCellRect(row, column, false);
                    Component renderer = table.prepareRenderer(table.getCellRenderer(row, column), row, column);
                    renderer.setBounds(0, 0, bounds.width, bounds.height);
                    if (renderer instanceof Container container) {
                        container.doLayout();
                        button = SwingUtilities.getDeepestComponentAt(container, event.getX() - bounds.x,
                                event.getY() - bounds.y) instanceof JButton;
                    }
                }
                table.setCursor(Cursor.getPredefinedCursor(button ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseExited(java.awt.event.MouseEvent event) { table.setCursor(Cursor.getDefaultCursor()); }
        });
        sorter.setSortable(4, false);
        sorter.addRowSorterListener(event -> updateCount());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { filter(); }
            public void removeUpdate(DocumentEvent event) { filter(); }
            public void changedUpdate(DocumentEvent event) { filter(); }
        });
        JPanel tableArea = new JPanel(new BorderLayout());
        tableArea.setOpaque(false);
        JLabel hint = Theme.label("Selecciona ▾ en una columna para ordenar o filtrar", Theme.BODY.deriveFont(Font.BOLD, 13f), Theme.TEXT_2);
        hint.setBorder(BorderFactory.createEmptyBorder(0, 2, 8, 2));
        tableArea.add(hint, BorderLayout.NORTH);
        JPanel tableContent = new JPanel(new BorderLayout());
        tableContent.setBackground(Theme.CARD);
        tableContent.setBorder(BorderFactory.createLineBorder(Theme.CARD_LINE));
        tableContent.add(table.getTableHeader(), BorderLayout.NORTH);
        tableContent.add(table, BorderLayout.CENTER);
        tableArea.add(tableContent, BorderLayout.CENTER);
        content.add(tableArea, BorderLayout.CENTER);
        JPanel pages = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pages.setOpaque(false); pages.add(previous); pages.add(next);
        previous.setEnabled(false); next.setEnabled(false);
        previous.addActionListener(event -> { offset = Math.max(0, offset - 50); reload(); });
        next.addActionListener(event -> { offset += 50; reload(); });
        content.add(pages, BorderLayout.SOUTH);
        searchDelay.setRepeats(false);
        add(content, BorderLayout.CENTER);
    }

    public void showUsers(List<Object> users) {
        model.setRowCount(0);
        for (Object item : users) {
            Map<?, ?> user = (Map<?, ?>) item;
            model.addRow(new Object[]{((Number) user.get("id")).longValue(), user.get("name"), user.get("email"), user.get("role"), ""});
        }
        updateCount();
    }

    private void filter() {
        offset = 0;
        requestVersion++;
        searchDelay.restart();
    }

    public void reload() {
        int version = ++requestVersion;
        String[] keys = {"id_filter", "name", "email", "role"};
        StringBuilder path = new StringBuilder("/api/admin/users-page?limit=50&offset=" + offset);
        path.append("&sort=").append(sortColumn).append("&descending=").append(descending);
        path.append("&q=").append(encode(search.getText()));
        for (int i = 0; i < keys.length; i++) path.append('&').append(keys[i]).append('=').append(encode(filters[i]));
        previous.setEnabled(false); next.setEnabled(false);
        Theme.runAsync(() -> client.getObject(path.toString()), response -> {
            if (version != requestVersion || !owner.isDisplayable()) return;
            total = ((Number) response.get("total")).intValue();
            if (offset >= total && offset > 0) { offset = Math.max(0, ((total - 1) / 50) * 50); reload(); return; }
            @SuppressWarnings("unchecked") List<Object> items = (List<Object>) response.get("items");
            showUsers(items);
            previous.setEnabled(offset > 0); next.setEnabled(offset + 50 < total);
        }, message -> {
            if (version != requestVersion || !owner.isDisplayable()) return;
            previous.setEnabled(offset > 0); next.setEnabled(offset + 50 < total);
            Theme.showError(owner, message);
        });
    }

    private static String encode(String text) { return java.net.URLEncoder.encode(text, java.nio.charset.StandardCharsets.UTF_8); }

    private static String normalize(String value) {
        return java.text.Normalizer.normalize(value.trim().toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    private void updateCount() { count.setText((total == 0 ? 0 : offset + 1) + "–" + (offset + model.getRowCount()) + " de " + total + " usuarios"); }

    private Map<String, Object> selected(int row) {
        int index = table.convertRowIndexToModel(row);
        if ("admin".equals(model.getValueAt(index, 3))) {
            Theme.showError(owner, "Las cuentas administradoras no se modifican desde este panel.");
            return null;
        }
        return Map.of("id", model.getValueAt(index, 0), "name", model.getValueAt(index, 1), "email", model.getValueAt(index, 2));
    }

    private void configureHeader() {
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 44));
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setToolTipText("Selecciona una columna para ordenar o filtrar");
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                       boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                int index = source.convertColumnIndexToModel(column);
                String sort = "";
                if (!sorter.getSortKeys().isEmpty() && sorter.getSortKeys().get(0).getColumn() == index) {
                    sort = sorter.getSortKeys().get(0).getSortOrder() == SortOrder.ASCENDING ? " ↑" : " ↓";
                }
                setText(value + (index < filters.length ? sort + (filters[index].isEmpty() ? " ▾" : " ● ▾") : ""));
                setForeground(index < filters.length && !filters[index].isEmpty() ? Theme.TEAL : Theme.TEXT);
                setBackground(Theme.BACKGROUND);
                setOpaque(true);
                setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
                setBorder(BorderFactory.createEmptyBorder(0, index == 4 ? 0 : 12, 0, 0));
                setHorizontalAlignment(index == 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setVerticalAlignment(SwingConstants.CENTER);
                return this;
            }
        });
        header.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int column = header.columnAtPoint(event.getPoint());
                header.setCursor(Cursor.getPredefinedCursor(column >= 0 && table.convertColumnIndexToModel(column) < filters.length
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
    }

    private void showColumnMenu(java.awt.event.MouseEvent event) {
        int viewColumn = table.getTableHeader().columnAtPoint(event.getPoint());
        if (viewColumn < 0) return;
        int column = table.convertColumnIndexToModel(viewColumn);
        if (column >= filters.length) return;
        JPopupMenu menu = new JPopupMenu();
        JMenuItem ascending = new JMenuItem("Ordenar ascendente ↑");
        ascending.addActionListener(action -> { sortColumn = new String[]{"id", "name", "email", "role"}[column]; descending = false; sorter.setSortKeys(List.of(new RowSorter.SortKey(column, SortOrder.ASCENDING))); filter(); });
        JMenuItem descending = new JMenuItem("Ordenar descendente ↓");
        descending.addActionListener(action -> { sortColumn = new String[]{"id", "name", "email", "role"}[column]; this.descending = true; sorter.setSortKeys(List.of(new RowSorter.SortKey(column, SortOrder.DESCENDING))); filter(); });
        JMenuItem filter = new JMenuItem("Filtrar " + model.getColumnName(column) + "…");
        filter.addActionListener(action -> {
            String value = (String) JOptionPane.showInputDialog(owner, "Mostrar filas que contengan:",
                    "Filtrar " + model.getColumnName(column), JOptionPane.PLAIN_MESSAGE, null, null, filters[column]);
            if (value != null) { filters[column] = value.trim(); filter(); table.getTableHeader().repaint(); }
        });
        JMenuItem clear = new JMenuItem("Quitar filtro de " + model.getColumnName(column));
        clear.setEnabled(!filters[column].isEmpty());
        clear.addActionListener(action -> { filters[column] = ""; filter(); table.getTableHeader().repaint(); });
        menu.add(ascending); menu.add(descending); menu.addSeparator(); menu.add(filter); menu.add(clear);
        Rectangle bounds = table.getTableHeader().getHeaderRect(viewColumn);
        menu.show(table.getTableHeader(), bounds.x, bounds.y + bounds.height);
    }

    private final class ActionCell extends AbstractCellEditor implements TableCellRenderer, TableCellEditor {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private final JButton edit = Theme.actionButton("Editar", new Color(0xA8DCCD), Theme.TEXT);
        private final JButton delete = Theme.actionButton("Eliminar", new Color(0xF2AFBA), Theme.TEXT);
        private Map<String, Object> user;

        ActionCell() {
            setupButton(edit, "edit.png", "Editar usuario");
            setupButton(delete, "delete.png", "Eliminar usuario");
            GridBagConstraints position = new GridBagConstraints();
            position.insets = new Insets(0, 3, 0, 3);
            panel.add(edit, position); panel.add(delete, position);
            edit.addActionListener(event -> { Map<String, Object> target = user; fireEditingStopped(); if (target != null) editUser(target); });
            delete.addActionListener(event -> { Map<String, Object> target = user; fireEditingStopped(); if (target != null) deleteUser(target); });
        }

        private void setupButton(JButton button, String file, String label) {
            java.net.URL image = UsersPanel.class.getResource("/images/" + file);
            if (image != null) {
                button.setIcon(new ImageIcon(new ImageIcon(image).getImage().getScaledInstance(18, 18, Image.SCALE_SMOOTH)));
                button.setText("");
            }
            button.setBorder(BorderFactory.createEmptyBorder(7, 9, 7, 9));
            button.setToolTipText(label);
            button.getAccessibleContext().setAccessibleName(label);
        }

        @Override public Object getCellEditorValue() { return ""; }
        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                   boolean focused, int row, int column) {
            boolean admin = "admin".equals(model.getValueAt(source.convertRowIndexToModel(row), 3));
            edit.setVisible(!admin); delete.setVisible(!admin);
            panel.setBackground(selected ? source.getSelectionBackground() : Theme.CARD);
            panel.setToolTipText(admin ? "Cuenta administradora protegida" : null);
            return panel;
        }
        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected, int row, int column) {
            user = selected(row);
            edit.setVisible(true); delete.setVisible(true);
            panel.setBackground(source.getSelectionBackground());
            return panel;
        }
    }

    private void editUser(Map<String, Object> user) {
        JTextField name = new JTextField(user == null ? "" : user.get("name").toString(), 24);
        JTextField email = new JTextField(user == null ? "" : user.get("email").toString(), 24);
        if (!showUserForm(user == null, name, email)) return;
        String n = name.getText().trim(), e = email.getText().trim();
        if (n.isEmpty() || e.isEmpty()) { Theme.showError(owner, "Escribe el nombre y el correo."); return; }
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("name", n); body.put("email", e);
        if (user == null) body.put("consent", true); // El formulario no deja guardar sin marcar la casilla.
        Theme.runAsync(() -> user == null ? client.post("/api/admin/users", body)
                : client.put("/api/admin/users/" + user.get("id"), body), result -> {
            onChange.run();
            if (user == null) JOptionPane.showMessageDialog(owner,
                    "Cuenta creada. La persona recibirá un enlace para crear su contraseña.");
        }, message -> Theme.showError(owner, message));
    }

    private boolean showUserForm(boolean creating, JTextField name, JTextField email) {
        JDialog dialog = new JDialog(owner, creating ? "Nuevo usuario" : "Editar usuario", true);
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.MINT);
        header.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        header.add(Theme.label("ADMINISTRACIÓN DE CUENTAS", Theme.OVERLINE, Theme.TEAL));
        header.add(Box.createVerticalStrut(5));
        header.add(Theme.label(creating ? "Nuevo usuario" : "Editar usuario", Theme.TITLE.deriveFont(21f), Theme.TEXT));
        header.add(Box.createVerticalStrut(4));
        header.add(Theme.label("Completa la información de la cuenta.", Theme.BODY, Theme.TEXT_2));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(12, 18, 10, 18));
        addUserField(form, 0, "Nombre", name);
        addUserField(form, 1, "Correo electrónico", email);
        email.setEditable(creating); // Solo la persona cambia su correo.
        JCheckBox consent = new JCheckBox("Tengo la autorización de esta persona (Ley 1581)");
        consent.setFont(Theme.BODY.deriveFont(13f));
        consent.setOpaque(false);
        GridBagConstraints note = new GridBagConstraints();
        note.gridx = 1;
        note.gridy = 2;
        note.anchor = GridBagConstraints.WEST;
        note.insets = new Insets(0, 4, 4, 4);
        if (creating) {
            form.add(consent, note);
            note.gridy = 3;
            form.add(Theme.label("Recibirá un enlace para crear su contraseña.", Theme.BODY.deriveFont(12f), Theme.TEXT_2), note);
        } else {
            form.add(Theme.label("El correo solo lo cambia la persona.", Theme.BODY.deriveFont(12f), Theme.TEXT_2), note);
        }
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 5));
        footer.setBackground(Theme.CARD);
        JButton cancel = Theme.secondaryButton("Cancelar");
        JButton save = Theme.primaryButton("Guardar");
        save.setEnabled(!creating);
        consent.addActionListener(event -> save.setEnabled(consent.isSelected()));
        boolean[] accepted = {false};
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> { accepted[0] = true; dialog.dispose(); });
        footer.add(cancel); footer.add(save);
        dialog.add(header, BorderLayout.NORTH);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.setSize(590, creating ? 390 : 340);
        dialog.setMinimumSize(new Dimension(500, 300));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return accepted[0];
    }

    private static void addUserField(JPanel form, int row, String label, JTextField input) {
        GridBagConstraints position = new GridBagConstraints();
        position.gridy = row;
        position.gridx = 0;
        position.anchor = GridBagConstraints.WEST;
        position.insets = new Insets(7, 4, 7, 12);
        JLabel caption = Theme.label(label, Theme.BODY.deriveFont(Font.BOLD), Theme.TEXT_2);
        caption.setLabelFor(input);
        form.add(caption, position);
        input.setFont(Theme.BODY);
        input.setOpaque(false);
        input.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JPanel field = Theme.roundedPanel(Theme.BACKGROUND, Theme.LINE, 16, 2);
        field.setLayout(new BorderLayout());
        field.add(input);
        position.gridx = 1;
        position.weightx = 1;
        position.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, position);
    }

    private void deleteUser(Map<String, Object> user) {
        boolean confirmed = ConfirmDeleteDialog.ask(owner, "ADMINISTRACIÓN DE CUENTAS", "Eliminar usuario",
                "¿Eliminar a " + user.get("name") + "?",
                "También se eliminarán sus entradas de diario, estados de ánimo, favoritos y ejercicios completados. Esta acción no se puede deshacer.");
        if (confirmed) {
            Theme.runAsync(() -> client.delete("/api/admin/users/" + user.get("id")), result -> onChange.run(), message -> Theme.showError(owner, message));
        }
    }
}
