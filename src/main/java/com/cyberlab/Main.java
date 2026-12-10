package com.cyberlab;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * CyberLab Asset Manager
 * A small Java Swing + SQLite application for managing authorized lab assets,
 * security findings and test activity logs.
 */
public class Main {
    private static final String DB_URL = "jdbc:sqlite:cyberlab.db";
    private static Connection connection;

    private static final Color BG = new Color(18, 23, 34);
    private static final Color PANEL = new Color(29, 37, 52);
    private static final Color PANEL_LIGHT = new Color(35, 47, 65);
    private static final Color BORDER = new Color(54, 68, 89);
    private static final Color ACCENT = new Color(61, 220, 151);
    private static final Color TEXT = new Color(230, 238, 247);
    private static final Color MUTED = new Color(151, 166, 186);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                connection = DriverManager.getConnection(DB_URL);
                try (Statement statement = connection.createStatement()) {
                    statement.execute("PRAGMA foreign_keys = ON");
                }
                initializeDatabase();
                applyLookAndFeel();
                new App().setVisible(true);
            } catch (Exception exception) {
                showError(null, exception);
            }
        });
    }

    private static void applyLookAndFeel() {
        try {
            // Use a cross-platform dark look and feel so Windows does not replace
            // Swing buttons, tabs, combo boxes, and table headers with bright native controls.
            FlatDarkLaf.setup();
            JFrame.setDefaultLookAndFeelDecorated(true);
            JDialog.setDefaultLookAndFeelDecorated(true);

            UIManager.put("Component.accentColor", ACCENT);
            UIManager.put("Component.focusColor", ACCENT);
            UIManager.put("Button.background", PANEL_LIGHT);
            UIManager.put("Button.foreground", TEXT);
            UIManager.put("Button.hoverBackground", new Color(48, 62, 82));
            UIManager.put("Button.pressedBackground", new Color(25, 34, 49));
            UIManager.put("TabbedPane.background", BG);
            UIManager.put("TabbedPane.foreground", TEXT);
            UIManager.put("TabbedPane.selectedBackground", PANEL);
            UIManager.put("TabbedPane.underlineColor", ACCENT);
            UIManager.put("Table.background", PANEL);
            UIManager.put("Table.foreground", TEXT);
            UIManager.put("TableHeader.background", PANEL_LIGHT);
            UIManager.put("TableHeader.foreground", ACCENT);
            UIManager.put("ComboBox.background", PANEL_LIGHT);
            UIManager.put("ComboBox.foreground", TEXT);
            UIManager.put("TextField.background", PANEL_LIGHT);
            UIManager.put("TextField.foreground", TEXT);
            UIManager.put("TextField.caretForeground", TEXT);
            UIManager.put("TitlePane.background", BG);
            UIManager.put("TitlePane.foreground", TEXT);
            UIManager.put("TitlePane.inactiveBackground", PANEL);
            UIManager.put("TitlePane.inactiveForeground", MUTED);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to initialize the dark interface theme.", exception);
        }
    }

    private static void initializeDatabase() throws SQLException {
        String[] statements = {
            "CREATE TABLE IF NOT EXISTS assets (" +
                "asset_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "hostname TEXT NOT NULL, ip_address TEXT, asset_type TEXT, " +
                "operating_system TEXT, owner TEXT, " +
                "status TEXT NOT NULL DEFAULT 'Active', date_added TEXT DEFAULT CURRENT_DATE)",
            "CREATE TABLE IF NOT EXISTS vulnerabilities (" +
                "vulnerability_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "asset_id INTEGER NOT NULL, title TEXT NOT NULL, severity TEXT NOT NULL, " +
                "description TEXT, status TEXT NOT NULL DEFAULT 'Open', " +
                "discovered_date TEXT DEFAULT CURRENT_DATE, " +
                "FOREIGN KEY(asset_id) REFERENCES assets(asset_id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS test_logs (" +
                "log_id INTEGER PRIMARY KEY AUTOINCREMENT, asset_id INTEGER NOT NULL, " +
                "activity TEXT NOT NULL, notes TEXT, test_date TEXT DEFAULT CURRENT_DATE, " +
                "FOREIGN KEY(asset_id) REFERENCES assets(asset_id) ON DELETE CASCADE)"
        };

        try (Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private static void showError(Component parent, Exception exception) {
        JOptionPane.showMessageDialog(parent,
            exception.getMessage() == null ? exception.toString() : exception.getMessage(),
            "CyberLab Error", JOptionPane.ERROR_MESSAGE);
    }

    private static class App extends JFrame {
        private static final long serialVersionUID = 1L;
        private final JLabel totalAssetsValue = metricValueLabel();
        private final JLabel findingsValue = metricValueLabel();
        private final JLabel testLogsValue = metricValueLabel();

        App() {
            setTitle("CyberLab | Asset Manager");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setMinimumSize(new Dimension(1050, 680));
            setSize(1250, 780);
            setLocationRelativeTo(null);
            getContentPane().setBackground(BG);
            setLayout(new BorderLayout(0, 12));

            add(createHeader(), BorderLayout.NORTH);

            JTabbedPane tabs = new JTabbedPane();
            tabs.setBackground(PANEL);
            tabs.setForeground(TEXT);
            tabs.setFont(new Font("SansSerif", Font.BOLD, 13));
            tabs.addTab("Overview", createOverview());
            tabs.addTab("Assets", createCrudPanel("assets"));
            tabs.addTab("Findings", createCrudPanel("vulnerabilities"));
            tabs.addTab("Test Logs", createCrudPanel("test_logs"));
            tabs.addChangeListener(event -> {
                if (tabs.getSelectedIndex() == 0) {
                    refreshDashboard();
                }
            });
            add(tabs, BorderLayout.CENTER);
            refreshDashboard();
        }

        private JPanel createHeader() {
            JPanel header = new JPanel(new BorderLayout());
            header.setBackground(BG);
            header.setBorder(new EmptyBorder(20, 24, 5, 24));

            JLabel title = new JLabel("CYBERLAB  /  ASSET MANAGER");
            title.setForeground(ACCENT);
            title.setFont(new Font("SansSerif", Font.BOLD, 25));

            JLabel subtitle = new JLabel("Authorized lab inventory and security-record management");
            subtitle.setForeground(MUTED);
            subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(title);
            text.add(Box.createVerticalStrut(5));
            text.add(subtitle);
            header.add(text, BorderLayout.WEST);
            return header;
        }

        private JPanel createOverview() {
            JPanel page = new JPanel(new BorderLayout(0, 18));
            page.setBackground(BG);
            page.setBorder(new EmptyBorder(22, 22, 22, 22));

            JPanel intro = new JPanel();
            intro.setBackground(BG);
            intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
            JLabel heading = new JLabel("LAB OVERVIEW");
            heading.setForeground(TEXT);
            heading.setFont(new Font("SansSerif", Font.BOLD, 18));
            JLabel description = new JLabel("A quick summary of the assets and security activity recorded in this lab.");
            description.setForeground(MUTED);
            description.setFont(new Font("SansSerif", Font.PLAIN, 13));
            intro.add(heading);
            intro.add(Box.createVerticalStrut(6));
            intro.add(description);
            page.add(intro, BorderLayout.NORTH);

            JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
            cards.setOpaque(false);
            cards.setPreferredSize(new Dimension(900, 172));
            cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 172));
            cards.add(createMetricCard("TOTAL ASSETS", totalAssetsValue, "Registered lab systems and equipment"));
            cards.add(createMetricCard("SECURITY FINDINGS", findingsValue, "Findings recorded against lab assets"));
            cards.add(createMetricCard("TEST LOGS", testLogsValue, "Documented audit and review activities"));

            JPanel cardHolder = new JPanel(new BorderLayout());
            cardHolder.setOpaque(false);
            cardHolder.add(cards, BorderLayout.NORTH);
            page.add(cardHolder, BorderLayout.CENTER);

            JLabel footer = new JLabel("CyberLab  •  Local database storage  •  Authorized lab use only");
            footer.setForeground(MUTED);
            footer.setFont(new Font("SansSerif", Font.PLAIN, 12));
            page.add(footer, BorderLayout.SOUTH);
            return page;
        }

        private JPanel createMetricCard(String title, JLabel value, String detail) {
            JPanel card = new JPanel(new BorderLayout(0, 8));
            card.setBackground(PANEL);
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(18, 20, 16, 20)));

            JLabel label = new JLabel(title);
            label.setForeground(MUTED);
            label.setFont(new Font("SansSerif", Font.BOLD, 13));

            JLabel hint = new JLabel(detail);
            hint.setForeground(MUTED);
            hint.setFont(new Font("SansSerif", Font.PLAIN, 11));

            card.add(label, BorderLayout.NORTH);
            card.add(value, BorderLayout.CENTER);
            card.add(hint, BorderLayout.SOUTH);
            return card;
        }

        private void refreshDashboard() {
            try {
                totalAssetsValue.setText(String.valueOf(countRows("assets")));
                findingsValue.setText(String.valueOf(countRows("vulnerabilities")));
                testLogsValue.setText(String.valueOf(countRows("test_logs")));
            } catch (SQLException exception) {
                showError(this, exception);
            }
        }

        private int countRows(String table) throws SQLException {
            // Table names are constants from this application, never user input.
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
                result.next();
                return result.getInt(1);
            }
        }

        private JPanel createCrudPanel(String table) {
            JPanel page = new JPanel(new BorderLayout(10, 10));
            page.setBackground(BG);
            page.setBorder(new EmptyBorder(14, 14, 12, 14));

            JTable dataTable = new JTable();
            styleTable(dataTable, table);
            refreshTable(dataTable, table);

            JScrollPane scrollPane = new JScrollPane(dataTable);
            scrollPane.getViewport().setBackground(PANEL);
            scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
            page.add(scrollPane, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
            actions.setBackground(BG);
            JButton addButton = createButton("+ Add");
            JButton editButton = createButton("Edit selected");
            JButton deleteButton = createButton("Delete selected");
            JButton refreshButton = createButton("Refresh");
            JButton searchButton = createButton("Search");
            actions.add(addButton);
            actions.add(editButton);
            actions.add(deleteButton);
            actions.add(refreshButton);
            actions.add(searchButton);
            page.add(actions, BorderLayout.SOUTH);

            addButton.addActionListener(event -> showRecordDialog(table, null, dataTable));
            editButton.addActionListener(event -> {
                int selected = selectedModelRow(dataTable);
                if (selected < 0) {
                    showMessage("Select a record first.");
                    return;
                }
                showRecordDialog(table, selected, dataTable);
            });
            deleteButton.addActionListener(event -> {
                int selected = selectedModelRow(dataTable);
                if (selected < 0) {
                    showMessage("Select a record first.");
                    return;
                }
                int id = Integer.parseInt(String.valueOf(dataTable.getModel().getValueAt(selected, 0)));
                int answer = JOptionPane.showConfirmDialog(this,
                    "Delete the selected record? Related records may also be deleted.",
                    "Confirm deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer == JOptionPane.YES_OPTION) {
                    try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM " + table + " WHERE " + columns(table)[0] + " = ?")) {
                        statement.setInt(1, id);
                        statement.executeUpdate();
                        refreshTable(dataTable, table);
                        refreshDashboard();
                    } catch (Exception exception) {
                        showError(this, exception);
                    }
                }
            });
            refreshButton.addActionListener(event -> {
                refreshTable(dataTable, table);
                refreshDashboard();
            });
            searchButton.addActionListener(event -> {
                String keyword = JOptionPane.showInputDialog(this, "Enter a search keyword:", "Search records", JOptionPane.QUESTION_MESSAGE);
                if (keyword != null) {
                    try {
                        searchTable(dataTable, table, keyword.trim());
                    } catch (Exception exception) {
                        showError(this, exception);
                    }
                }
            });
            return page;
        }

        private int selectedModelRow(JTable table) {
            int selected = table.getSelectedRow();
            return selected < 0 ? -1 : table.convertRowIndexToModel(selected);
        }

        private void styleTable(JTable table, String tableName) {
            table.setBackground(PANEL);
            table.setForeground(TEXT);
            table.setGridColor(BORDER);
            table.setRowHeight(34);
            table.setFont(new Font("SansSerif", Font.PLAIN, 13));
            table.setSelectionBackground(new Color(45, 95, 91));
            table.setSelectionForeground(Color.WHITE);
            table.setShowVerticalLines(true);
            table.setShowHorizontalLines(true);
            table.setFillsViewportHeight(true);
            table.setAutoCreateRowSorter(true);
            table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

            JTableHeader header = table.getTableHeader();
            header.setBackground(PANEL_LIGHT);
            header.setForeground(ACCENT);
            header.setOpaque(true);
            header.setFont(new Font("SansSerif", Font.BOLD, 13));
            header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
            header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
            header.setReorderingAllowed(false);

            table.setToolTipText("Select a row to edit or delete it. Long text is available in cell tooltips.");
            table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent event) {
                    int row = table.rowAtPoint(event.getPoint());
                    int column = table.columnAtPoint(event.getPoint());
                    if (row >= 0 && column >= 0) {
                        Object value = table.getValueAt(row, column);
                        table.setToolTipText(value == null ? null : String.valueOf(value));
                    }
                }
            });
            setColumnWidths(table, tableName);
        }

        private void setColumnWidths(JTable table, String tableName) {
            int[] widths = switch (tableName) {
                case "assets" -> new int[]{70, 155, 125, 140, 155, 120, 110, 115};
                case "vulnerabilities" -> new int[]{85, 75, 190, 110, 340, 140, 135};
                default -> new int[]{75, 75, 190, 420, 135};
            };
            for (int index = 0; index < Math.min(widths.length, table.getColumnModel().getColumnCount()); index++) {
                table.getColumnModel().getColumn(index).setPreferredWidth(widths[index]);
                table.getColumnModel().getColumn(index).setMinWidth(Math.min(widths[index], 65));
            }
        }

        private void refreshTable(JTable table, String tableName) {
            String sql = "SELECT * FROM " + tableName + " ORDER BY 1 DESC";
            try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
                populateTable(table, result, tableName);
            } catch (Exception exception) {
                showError(this, exception);
            }
        }

        private void searchTable(JTable table, String tableName, String keyword) throws SQLException {
            String[] columns = columns(tableName);
            StringBuilder sql = new StringBuilder("SELECT * FROM ").append(tableName).append(" WHERE ");
            for (int index = 1; index < columns.length; index++) {
                if (index > 1) sql.append(" OR ");
                sql.append(columns[index]).append(" LIKE ?");
            }
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int index = 1; index < columns.length; index++) {
                    statement.setString(index, "%" + keyword + "%");
                }
                try (ResultSet result = statement.executeQuery()) {
                    populateTable(table, result, tableName);
                }
            }
        }

        private void populateTable(JTable table, ResultSet result, String tableName) throws SQLException {
            String[] labels = displayColumns(tableName);
            DefaultTableModel model = new DefaultTableModel(labels, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            ResultSetMetaData metadata = result.getMetaData();
            int count = metadata.getColumnCount();
            while (result.next()) {
                Object[] row = new Object[count];
                for (int index = 0; index < count; index++) {
                    row[index] = result.getObject(index + 1);
                }
                model.addRow(row);
            }
            table.setModel(model);
            styleTable(table, tableName);
            setColumnWidths(table, tableName);
        }

        private void showRecordDialog(String tableName, Integer modelRow, JTable table) {
            String[] dbColumns = columns(tableName);
            Map<String, String> existing = new LinkedHashMap<>();
            if (modelRow != null) {
                for (int index = 1; index < dbColumns.length; index++) {
                    Object value = table.getModel().getValueAt(modelRow, index);
                    existing.put(dbColumns[index], value == null ? "" : String.valueOf(value));
                }
            }

            JDialog dialog = new JDialog(this, modelRow == null ? "Add record" : "Edit record", true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.getContentPane().setBackground(BG);
            dialog.setLayout(new BorderLayout(12, 12));

            JLabel heading = new JLabel(modelRow == null ? "  ADD NEW RECORD" : "  EDIT RECORD");
            heading.setOpaque(true);
            heading.setBackground(PANEL_LIGHT);
            heading.setForeground(ACCENT);
            heading.setFont(new Font("SansSerif", Font.BOLD, 15));
            heading.setBorder(new EmptyBorder(14, 8, 14, 8));
            dialog.add(heading, BorderLayout.NORTH);

            JPanel form = new JPanel(new GridBagLayout());
            form.setBackground(BG);
            form.setBorder(new EmptyBorder(8, 18, 8, 18));
            Map<String, JComponent> inputs = new LinkedHashMap<>();
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.insets = new Insets(7, 7, 7, 7);
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.weightx = 0;

            for (int index = 1; index < dbColumns.length; index++) {
                String column = dbColumns[index];
                JLabel label = new JLabel(labelFor(column));
                label.setForeground(TEXT);
                label.setFont(new Font("SansSerif", Font.BOLD, 13));
                JComponent input = createInput(tableName, column, existing.get(column));
                inputs.put(column, input);

                constraints.gridx = 0;
                constraints.gridy = index - 1;
                constraints.weightx = 0;
                form.add(label, constraints);
                constraints.gridx = 1;
                constraints.weightx = 1;
                form.add(input, constraints);
            }

            JScrollPane formScroll = new JScrollPane(form);
            formScroll.setBorder(BorderFactory.createEmptyBorder());
            formScroll.getViewport().setBackground(BG);
            dialog.add(formScroll, BorderLayout.CENTER);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
            buttons.setBackground(BG);
            JButton save = createButton("Save record");
            JButton cancel = createButton("Cancel");
            buttons.add(cancel);
            buttons.add(save);
            dialog.add(buttons, BorderLayout.SOUTH);

            cancel.addActionListener(event -> dialog.dispose());
            save.addActionListener(event -> {
                try {
                    saveRecord(tableName, dbColumns, inputs, modelRow, table);
                    refreshTable(table, tableName);
                    refreshDashboard();
                    dialog.dispose();
                } catch (Exception exception) {
                    showError(dialog, exception);
                }
            });

            dialog.setMinimumSize(new Dimension(520, 300));
            dialog.setSize(600, Math.min(620, 190 + (dbColumns.length - 1) * 52));
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        }

        private JComponent createInput(String tableName, String column, String currentValue) {
            if (column.equals("asset_id")) {
                JComboBox<AssetOption> combo = new JComboBox<>();
                combo.setFont(new Font("SansSerif", Font.PLAIN, 13));
                try (Statement statement = connection.createStatement();
                     ResultSet result = statement.executeQuery("SELECT asset_id, hostname FROM assets ORDER BY hostname")) {
                    while (result.next()) {
                        combo.addItem(new AssetOption(result.getInt("asset_id"), result.getString("hostname")));
                    }
                } catch (SQLException exception) {
                    showError(this, exception);
                }
                if (currentValue != null && !currentValue.isBlank()) {
                    int wanted = Integer.parseInt(currentValue);
                    for (int index = 0; index < combo.getItemCount(); index++) {
                        if (combo.getItemAt(index).id == wanted) {
                            combo.setSelectedIndex(index);
                            break;
                        }
                    }
                }
                combo.setToolTipText("Choose the lab asset associated with this record.");
                return combo;
            }

            String[] choices = choicesFor(tableName, column);
            if (choices != null) {
                JComboBox<String> combo = new JComboBox<>(choices);
                combo.setFont(new Font("SansSerif", Font.PLAIN, 13));
                combo.setBackground(PANEL_LIGHT);
                combo.setForeground(TEXT);
                combo.setOpaque(true);
                if (currentValue != null && !currentValue.isBlank()) {
                    ensureComboContains(combo, currentValue);
                    combo.setSelectedItem(currentValue);
                }
                return combo;
            }

            JTextField field = new JTextField(currentValue == null ? "" : currentValue, 22);
            field.setFont(new Font("SansSerif", Font.PLAIN, 13));
            if ((column.equals("date_added") || column.equals("discovered_date") || column.equals("test_date"))
                && (currentValue == null || currentValue.isBlank())) {
                field.setText(LocalDate.now().toString());
            }
            if (column.equals("date_added") || column.equals("discovered_date") || column.equals("test_date")) {
                field.setToolTipText("Enter the date in YYYY-MM-DD format.");
            }
            return field;
        }

        private String[] choicesFor(String tableName, String column) {
            if (tableName.equals("assets") && column.equals("asset_type")) {
                return new String[]{"Workstation", "Laptop", "Server", "Virtual Machine", "Network Device", "Router", "Firewall", "Other"};
            }
            if (tableName.equals("assets") && column.equals("operating_system")) {
                return new String[]{"Windows 11", "Windows 10", "Windows Server", "Kali Linux", "Ubuntu", "Debian", "Other"};
            }
            if (tableName.equals("assets") && column.equals("status")) {
                return new String[]{"Online", "Offline", "Maintenance", "Retired", "Active"};
            }
            if (tableName.equals("vulnerabilities") && column.equals("severity")) {
                return new String[]{"Critical", "High", "Medium", "Low", "Informational"};
            }
            if (tableName.equals("vulnerabilities") && column.equals("status")) {
                return new String[]{"Open", "In Progress", "Resolved", "Accepted", "Not Confirmed"};
            }
            if (tableName.equals("test_logs") && column.equals("activity")) {
                return new String[]{"Security Audit", "Vulnerability Assessment", "Configuration Review", "Patch Verification", "Inventory Check", "Other"};
            }
            return null;
        }

        private void ensureComboContains(JComboBox<String> combo, String value) {
            for (int index = 0; index < combo.getItemCount(); index++) {
                if (combo.getItemAt(index).equals(value)) {
                    return;
                }
            }
            // Keep older or custom values editable during updates rather than silently replacing them.
            combo.addItem(value);
        }

        private void saveRecord(String tableName, String[] dbColumns, Map<String, JComponent> inputs,
                                Integer modelRow, JTable table) throws Exception {
            Map<String, String> values = new LinkedHashMap<>();
            for (String column : inputs.keySet()) {
                JComponent component = inputs.get(column);
                String value;
                if (component instanceof JComboBox<?> combo) {
                    Object selected = combo.getSelectedItem();
                    if (selected instanceof AssetOption asset) {
                        value = String.valueOf(asset.id);
                    } else {
                        value = selected == null ? "" : String.valueOf(selected);
                    }
                } else {
                    value = ((JTextField) component).getText().trim();
                }
                values.put(column, value.trim());
            }

            if (tableName.equals("assets") && values.getOrDefault("hostname", "").isBlank()) {
                throw new IllegalArgumentException("Hostname is required.");
            }
            if ((tableName.equals("vulnerabilities") || tableName.equals("test_logs"))
                && values.getOrDefault("asset_id", "").isBlank()) {
                throw new IllegalArgumentException("Add an asset before creating a finding or test log.");
            }
            if (tableName.equals("vulnerabilities") && values.getOrDefault("title", "").isBlank()) {
                throw new IllegalArgumentException("Finding title is required.");
            }
            if (tableName.equals("test_logs") && values.getOrDefault("activity", "").isBlank()) {
                throw new IllegalArgumentException("Activity is required.");
            }

            String sql;
            if (modelRow == null) {
                sql = "INSERT INTO " + tableName + " (" +
                    String.join(",", Arrays.copyOfRange(dbColumns, 1, dbColumns.length)) +
                    ") VALUES (" + String.join(",", Collections.nCopies(dbColumns.length - 1, "?")) + ")";
            } else {
                String[] fields = Arrays.copyOfRange(dbColumns, 1, dbColumns.length);
                java.util.List<String> assignments = new ArrayList<>();
                for (String field : fields) assignments.add(field + " = ?");
                sql = "UPDATE " + tableName + " SET " + String.join(",", assignments) +
                    " WHERE " + dbColumns[0] + " = ?";
            }

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int parameter = 1;
                for (String column : values.keySet()) {
                    String value = values.get(column);
                    if (column.equals("asset_id")) {
                        statement.setInt(parameter++, Integer.parseInt(value));
                    } else {
                        statement.setString(parameter++, value.isBlank() ? null : value);
                    }
                }
                if (modelRow != null) {
                    int id = Integer.parseInt(String.valueOf(table.getModel().getValueAt(modelRow, 0)));
                    statement.setInt(parameter, id);
                }
                statement.executeUpdate();
            }
        }

        private String[] columns(String tableName) {
            return switch (tableName) {
                case "assets" -> new String[]{"asset_id", "hostname", "ip_address", "asset_type", "operating_system", "owner", "status", "date_added"};
                case "vulnerabilities" -> new String[]{"vulnerability_id", "asset_id", "title", "severity", "description", "status", "discovered_date"};
                case "test_logs" -> new String[]{"log_id", "asset_id", "activity", "notes", "test_date"};
                default -> throw new IllegalArgumentException("Unknown table: " + tableName);
            };
        }

        private String[] displayColumns(String tableName) {
            return switch (tableName) {
                case "assets" -> new String[]{"Asset ID", "Hostname", "IP Address", "Asset Type", "Operating System", "Owner", "Status", "Date Added"};
                case "vulnerabilities" -> new String[]{"Finding ID", "Asset ID", "Title", "Severity", "Description", "Status", "Discovered Date"};
                case "test_logs" -> new String[]{"Log ID", "Asset ID", "Activity", "Notes", "Test Date"};
                default -> throw new IllegalArgumentException("Unknown table: " + tableName);
            };
        }

        private String labelFor(String column) {
            String[] words = column.split("_");
            StringBuilder label = new StringBuilder();
            for (String word : words) {
                if (!label.isEmpty()) label.append(' ');
                label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
            return label.toString();
        }

        private JButton createButton(String text) {
            JButton button = new JButton(text);
            button.setBackground(PANEL_LIGHT);
            button.setForeground(TEXT);
            button.setOpaque(true);
            button.setContentAreaFilled(true);
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(8, 14, 8, 14)));
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return button;
        }

        private void showMessage(String message) {
            JOptionPane.showMessageDialog(this, message, "CyberLab", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private static JLabel metricValueLabel() {
        JLabel value = new JLabel("0");
        value.setForeground(ACCENT);
        value.setFont(new Font("SansSerif", Font.BOLD, 42));
        return value;
    }

    private static class AssetOption {
        private final int id;
        private final String hostname;

        private AssetOption(int id, String hostname) {
            this.id = id;
            this.hostname = hostname == null ? "Unnamed asset" : hostname;
        }

        @Override
        public String toString() {
            return id + "  —  " + hostname;
        }
    }
}
