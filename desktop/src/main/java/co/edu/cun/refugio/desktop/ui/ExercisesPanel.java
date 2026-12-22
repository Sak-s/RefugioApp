package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import co.edu.cun.refugio.desktop.model.Exercise;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.JTextField;
import javax.swing.JLabel;
import javax.swing.RowFilter;
import javax.swing.AbstractCellEditor;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pestaña de gestión del catálogo de ejercicios (RF2). */
public final class ExercisesPanel extends JPanel {

    private final ApiClient client;
    private final JFrame owner;
    private final ExerciseTableModel model = new ExerciseTableModel();
    private final JTable table = new JTable(model) {
        @Override public String getToolTipText(java.awt.event.MouseEvent event) {
            int row = rowAtPoint(event.getPoint()), column = columnAtPoint(event.getPoint());
            if (row < 0 || column < 0 || convertColumnIndexToModel(column) != 6) return null;
            Rectangle cell = getCellRect(row, column, false);
            Component renderer = prepareRenderer(getCellRenderer(row, column), row, column);
            renderer.setBounds(0, 0, cell.width, cell.height);
            if (renderer instanceof java.awt.Container container) {
                container.doLayout();
                Component target = SwingUtilities.getDeepestComponentAt(container, event.getX() - cell.x, event.getY() - cell.y);
                if (target instanceof JButton button) return button.getToolTipText();
            }
            return null;
        }
        @Override protected JTableHeader createDefaultTableHeader() {
            return new JTableHeader(columnModel) {
                @Override protected void processMouseEvent(java.awt.event.MouseEvent event) {
                    if (event.getID() == java.awt.event.MouseEvent.MOUSE_CLICKED
                            && javax.swing.SwingUtilities.isLeftMouseButton(event)) {
                        showColumnMenu(event);
                        return;
                    }
                    super.processMouseEvent(event);
                }
            };
        }
    };
    private final TableRowSorter<ExerciseTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = new JTextField();
    private final String[] filters = {"", "", "", "", "", ""};
    private final JLabel count = Theme.label(" ", Theme.BODY, Theme.TEXT_2);
    private final Runnable onChange;

    public ExercisesPanel(ApiClient client, JFrame owner, Runnable onChange) {
        super(new BorderLayout(0, 18));
        this.client = client;
        this.owner = owner;
        this.onChange = onChange;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        table.setRowHeight(62);
        table.setToolTipText("");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(Theme.BODY);
        table.setForeground(Theme.TEXT_2);
        table.setBackground(Theme.CARD);
        table.setSelectionBackground(Theme.MINT);
        table.setSelectionForeground(Theme.TEXT);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.CARD_LINE);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        JTableHeader header = table.getTableHeader();
        header.setBackground(Theme.BACKGROUND);
        header.setForeground(Theme.TEXT);
        header.setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
        header.setPreferredSize(new java.awt.Dimension(0, 44));
        header.setToolTipText("Selecciona una columna para ordenar o filtrar");
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                        boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                int modelColumn = source.convertColumnIndexToModel(column);
                String sortMarker = "";
                if (!sorter.getSortKeys().isEmpty() && sorter.getSortKeys().get(0).getColumn() == modelColumn) {
                    sortMarker = sorter.getSortKeys().get(0).getSortOrder() == javax.swing.SortOrder.ASCENDING ? " ↑" : " ↓";
                }
                String marker = modelColumn < filters.length ? sortMarker + (filters[modelColumn].isEmpty() ? " ▾" : " ● ▾") : "";
                setText(String.valueOf(value) + marker);
                setFont(Theme.BODY.deriveFont(Font.BOLD, 14f));
                setForeground(modelColumn < filters.length && !filters[modelColumn].isEmpty() ? Theme.TEAL : Theme.TEXT);
                setBackground(Theme.BACKGROUND);
                setOpaque(true);
                boolean centered = centeredColumn(modelColumn);
                setBorder(BorderFactory.createEmptyBorder(0, centered ? 0 : 12, 0, 0));
                setHorizontalAlignment(centered ? SwingConstants.CENTER : SwingConstants.LEFT);
                setVerticalAlignment(SwingConstants.CENTER);
                return this;
            }
        });
        header.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int column = header.columnAtPoint(event.getPoint());
                boolean clickable = column >= 0 && table.convertColumnIndexToModel(column) < filters.length;
                header.setCursor(java.awt.Cursor.getPredefinedCursor(clickable
                        ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        });
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
        CellRenderer cellRenderer = new CellRenderer();
        table.setDefaultRenderer(Object.class, cellRenderer);
        table.setDefaultRenderer(String.class, cellRenderer);
        table.setDefaultRenderer(Integer.class, cellRenderer);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(0).setPreferredWidth(220);
        table.getColumnModel().getColumn(6).setPreferredWidth(180);
        table.getColumnModel().getColumn(6).setMinWidth(160);
        table.getColumnModel().getColumn(6).setCellRenderer(new ActionCell());
        table.getColumnModel().getColumn(6).setCellEditor(new ActionCell());
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent event) {
                int viewColumn = table.columnAtPoint(event.getPoint());
                int viewRow = table.rowAtPoint(event.getPoint());
                boolean actions = isOverActionButton(viewRow, viewColumn, event.getPoint());
                table.setCursor(java.awt.Cursor.getPredefinedCursor(
                        actions ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(java.awt.event.MouseEvent event) {
                table.setCursor(java.awt.Cursor.getDefaultCursor());
            }
        });
        sorter.setSortable(6, false);
        sorter.addRowSorterListener(event -> updateCount());
        watch(search);
        table.getInputMap().put(KeyStroke.getKeyStroke("control C"), "copy-exercise");
        table.getActionMap().put("copy-exercise", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                copySelectedRow();
            }
        });
        add(toolbar(), BorderLayout.NORTH);
        add(tableCard(), BorderLayout.CENTER);
    }

    private static boolean centeredColumn(int column) {
        return column == 3 || column == 5 || column == 6;
    }

    private boolean isOverActionButton(int row, int column, java.awt.Point point) {
        if (row < 0 || column < 0 || table.convertColumnIndexToModel(column) != 6) return false;
        java.awt.Rectangle cell = table.getCellRect(row, column, false);
        Component renderer = table.prepareRenderer(table.getCellRenderer(row, column), row, column);
        renderer.setBounds(0, 0, cell.width, cell.height);
        if (renderer instanceof java.awt.Container container) {
            container.doLayout();
            Component target = javax.swing.SwingUtilities.getDeepestComponentAt(container, point.x - cell.x, point.y - cell.y);
            return target instanceof JButton;
        }
        return false;
    }

    public List<Exercise> exercises() {
        return List.copyOf(model.rows);
    }

    public void show(List<Exercise> exercises) {
        model.setRows(exercises);
        updateCount();
    }

    private JPanel toolbar() {
        JButton create = Theme.secondaryButton("+ Nuevo ejercicio");
        create.addActionListener(event -> create());
        JPanel bar = Theme.roundedPanel(Theme.NAVY, null, 24, 22);
        bar.setLayout(new BorderLayout(20, 0));
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new javax.swing.BoxLayout(copy, javax.swing.BoxLayout.Y_AXIS));
        copy.add(Theme.label("CONTENIDO DISPONIBLE", Theme.OVERLINE, Theme.MINT));
        copy.add(javax.swing.Box.createVerticalStrut(5));
        copy.add(Theme.label("Catálogo de ejercicios", Theme.TITLE.deriveFont(28f), java.awt.Color.WHITE));
        copy.add(javax.swing.Box.createVerticalStrut(4));
        copy.add(Theme.label("Crea y mantén las prácticas que verá la comunidad.", Theme.BODY, new java.awt.Color(0xCBD5E1)));
        JPanel actions = new JPanel(new java.awt.GridBagLayout());
        actions.setOpaque(false);
        actions.add(create);
        bar.add(copy, BorderLayout.CENTER);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private JPanel tableCard() {
        JPanel container = new JPanel(new BorderLayout(0, 12));
        container.setOpaque(false);
        JPanel controls = Theme.roundedPanel(Theme.CARD, Theme.CARD_LINE, 18, 16);
        controls.setLayout(new BorderLayout(18, 0));
        JPanel searchBox = new JPanel(new BorderLayout(10, 0));
        searchBox.setOpaque(false);
        searchBox.add(Theme.label("Buscar", Theme.BODY.deriveFont(Font.BOLD), Theme.TEXT), BorderLayout.WEST);
        search.setFont(Theme.BODY);
        search.setToolTipText("Busca en todas las columnas");
        search.setOpaque(false);
        search.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JPanel searchField = Theme.roundedPanel(Theme.CARD, Theme.LINE, 18, 1);
        searchField.setLayout(new BorderLayout());
        searchField.add(search, BorderLayout.CENTER);
        searchBox.setPreferredSize(new java.awt.Dimension(480, 38));
        searchBox.add(searchField, BorderLayout.CENTER);
        controls.add(searchBox, BorderLayout.WEST);
        controls.add(count, BorderLayout.EAST);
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
        container.add(controls, BorderLayout.NORTH);
        container.add(tableArea, BorderLayout.CENTER);
        return container;
    }

    private void showColumnMenu(java.awt.event.MouseEvent event) {
        int viewColumn = table.getTableHeader().columnAtPoint(event.getPoint());
        if (viewColumn < 0) return;
        int column = table.convertColumnIndexToModel(viewColumn);
        if (column >= filters.length) return;
        javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
        javax.swing.JMenuItem ascending = new javax.swing.JMenuItem("Ordenar ascendente ↑");
        ascending.addActionListener(action -> sorter.setSortKeys(List.of(new javax.swing.RowSorter.SortKey(column, javax.swing.SortOrder.ASCENDING))));
        javax.swing.JMenuItem descending = new javax.swing.JMenuItem("Ordenar descendente ↓");
        descending.addActionListener(action -> sorter.setSortKeys(List.of(new javax.swing.RowSorter.SortKey(column, javax.swing.SortOrder.DESCENDING))));
        javax.swing.JMenuItem filter = new javax.swing.JMenuItem("Filtrar " + model.getColumnName(column) + "…");
        filter.addActionListener(action -> {
            String value = (String) JOptionPane.showInputDialog(owner, "Mostrar filas que contengan:",
                    "Filtrar " + model.getColumnName(column), JOptionPane.PLAIN_MESSAGE, null, null, filters[column]);
            if (value != null) {
                filters[column] = value.trim();
                applyFilters();
                table.getTableHeader().repaint();
            }
        });
        javax.swing.JMenuItem clear = new javax.swing.JMenuItem("Quitar filtro de " + model.getColumnName(column));
        clear.setEnabled(!filters[column].isEmpty());
        clear.addActionListener(action -> { filters[column] = ""; applyFilters(); table.getTableHeader().repaint(); });
        menu.add(ascending);
        menu.add(descending);
        menu.addSeparator();
        menu.add(filter);
        menu.add(clear);
        java.awt.Rectangle bounds = table.getTableHeader().getHeaderRect(viewColumn);
        menu.show(table.getTableHeader(), bounds.x, bounds.y + bounds.height);
    }

    private void watch(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent event) { applyFilters(); }
        });
    }

    private void applyFilters() {
        String query = normalize(search.getText());
        sorter.setRowFilter(new RowFilter<ExerciseTableModel, Integer>() {
            @Override public boolean include(Entry<? extends ExerciseTableModel, ? extends Integer> entry) {
                boolean matchesSearch = query.isEmpty();
                for (int index = 0; index < filters.length; index++) {
                    String value = normalize(entry.getStringValue(index));
                    if (value.contains(query)) matchesSearch = true;
                    if (!value.contains(normalize(filters[index]))) return false;
                }
                return matchesSearch;
            }
        });
        updateCount();
    }

    private static String normalize(String value) {
        return java.text.Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private void updateCount() {
        count.setText(table.getRowCount() + " de " + model.getRowCount() + " ejercicios");
    }

    private void copySelectedRow() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        StringBuilder values = new StringBuilder();
        for (int column = 0; column < model.getColumnCount() - 1; column++) {
            if (column > 0) {
                values.append('\t');
            }
            values.append(model.getValueAt(table.convertRowIndexToModel(row), column));
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(values.toString()), null);
    }

    private void create() {
        new ExerciseDialog(owner, null).ask().ifPresent(exercise ->
                Theme.runAsync(() -> client.post("/api/exercises", exercise.toJson()), ok -> onChange.run(), this::error));
    }

    private void edit(Exercise current) {
        new ExerciseDialog(owner, current).ask().ifPresent(exercise ->
                Theme.runAsync(() -> client.put("/api/exercises/" + current.id(), exercise.toJson()), ok -> onChange.run(), this::error));
    }

    private void delete(Exercise exercise) {
        boolean confirmed = ConfirmDeleteDialog.ask(owner, "CATÁLOGO DE EJERCICIOS", "Eliminar ejercicio",
                "¿Eliminar \"" + exercise.title() + "\"?",
                "También se eliminarán sus registros de favoritos y ejercicios completados. Esta acción no se puede deshacer.");
        if (confirmed) {
            Theme.runAsync(() -> client.delete("/api/exercises/" + exercise.id()), ok -> onChange.run(), this::error);
        }
    }

    private void error(String message) {
        Theme.showError(owner, message);
    }

    /** Modelo de la tabla: solo lectura, una fila por ejercicio. */
    private static final class ExerciseTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {"Título", "Categoría", "Formato", "Minutos", "Estado", "Destacado", "Acciones"};
        private final List<Exercise> rows = new ArrayList<>();

        void setRows(List<Exercise> exercises) {
            rows.clear();
            rows.addAll(exercises);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 3 ? Integer.class : String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 6;
        }

        @Override
        public Object getValueAt(int row, int column) {
            Exercise exercise = rows.get(row);
            return switch (column) {
                case 0 -> exercise.title();
                case 1 -> exercise.categoryLabel();
                case 2 -> exercise.formatLabel();
                case 3 -> exercise.durationMin();
                case 4 -> exercise.active() ? "Publicado" : "Oculto";
                case 5 -> exercise.featured() ? "Sí" : "No";
                default -> "";
            };
        }
    }

    private final class ActionCell extends AbstractCellEditor implements TableCellRenderer, TableCellEditor {
        private final JPanel panel = new JPanel(new java.awt.GridBagLayout());
        private final JButton editButton = Theme.actionButton("Editar", new java.awt.Color(0xA8DCCD), Theme.TEXT);
        private final JButton deleteButton = Theme.actionButton("Eliminar", new java.awt.Color(0xF2AFBA), Theme.TEXT);
        private Exercise current;

        ActionCell() {
            java.net.URL editImage = ExercisesPanel.class.getResource("/images/edit.png");
            if (editImage != null) {
                java.awt.Image icon = new javax.swing.ImageIcon(editImage).getImage()
                        .getScaledInstance(18, 18, java.awt.Image.SCALE_SMOOTH);
                editButton.setIcon(new javax.swing.ImageIcon(icon));
                editButton.setText("");
            }
            editButton.setToolTipText("Editar ejercicio");
            editButton.getAccessibleContext().setAccessibleName("Editar ejercicio");
            java.net.URL deleteImage = ExercisesPanel.class.getResource("/images/delete.png");
            if (deleteImage != null) {
                java.awt.Image icon = new javax.swing.ImageIcon(deleteImage).getImage()
                        .getScaledInstance(18, 18, java.awt.Image.SCALE_SMOOTH);
                deleteButton.setIcon(new javax.swing.ImageIcon(icon));
                deleteButton.setText("");
            }
            deleteButton.setToolTipText("Eliminar ejercicio");
            deleteButton.getAccessibleContext().setAccessibleName("Eliminar ejercicio");
            editButton.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
            deleteButton.setFont(Theme.BODY.deriveFont(Font.BOLD, 12f));
            editButton.setBorder(BorderFactory.createEmptyBorder(7, 9, 7, 9));
            deleteButton.setBorder(BorderFactory.createEmptyBorder(7, 9, 7, 9));
            java.awt.GridBagConstraints position = new java.awt.GridBagConstraints();
            position.insets = new java.awt.Insets(0, 3, 0, 3);
            panel.add(editButton, position);
            panel.add(deleteButton, position);
            editButton.addActionListener(event -> { Exercise selected = current; fireEditingStopped(); if (selected != null) edit(selected); });
            deleteButton.addActionListener(event -> { Exercise selected = current; fireEditingStopped(); if (selected != null) delete(selected); });
        }

        @Override public Object getCellEditorValue() { return ""; }

        @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                  boolean focused, int row, int column) {
            panel.setBackground(selected ? source.getSelectionBackground() : Theme.CARD);
            return panel;
        }

        @Override public Component getTableCellEditorComponent(JTable source, Object value, boolean selected, int row, int column) {
            current = model.rows.get(source.convertRowIndexToModel(row));
            panel.setBackground(source.getSelectionBackground());
            return panel;
        }
    }

    /** Alinea celdas y convierte los estados de publicación en una señal rápida. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                                 boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setHorizontalAlignment(column == 3 || column == 5 ? SwingConstants.CENTER : SwingConstants.LEFT);
            setVerticalAlignment(SwingConstants.CENTER);
            setFont(Theme.BODY.deriveFont(column == 0 ? Font.BOLD : Font.PLAIN));
            if (!selected && column == 4) {
                setForeground("Publicado".equals(value) ? Theme.TEAL : Theme.MUTED);
            } else if (!selected) {
                setForeground(Theme.TEXT_2);
            }
            return this;
        }
    }
}
