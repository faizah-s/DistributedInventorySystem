import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.List;

/**
 * InventoryClient - Distributed Inventory Management System
 *
 * Personalization:
 * 	 Name       : Faizah
 *   Student ID   : 22215478
 *   Default Port : 5478
 *   Verify hash  : (31 * 5478) % 1000 = 818
 */
public class InventoryClient extends JFrame {

	// Serial version UID for serialization
    private static final long serialVersionUID = 22215478L;

    // Student information	
    private static final String NAME         = "Faizah";
    private static final String STUDENT_ID   = "22215478";
    private static final int    DEFAULT_PORT = 5478;

    // Theme 
    private static final Color BG_DARK      = new Color(15, 17, 23);
    private static final Color BG_PANEL     = new Color(22, 26, 35);
    private static final Color BG_CARD      = new Color(30, 35, 48);
    private static final Color BG_SIDEBAR   = new Color(18, 22, 30);
    private static final Color ACCENT       = new Color(99, 179, 237);
    private static final Color ACCENT_GREEN = new Color(72, 199, 142);
    private static final Color ACCENT_RED   = new Color(252, 100, 100);
    private static final Color ACCENT_AMBER = new Color(251, 191, 36);
    private static final Color TEXT_PRIMARY = new Color(226, 232, 240);
    private static final Color TEXT_MUTED   = new Color(113, 128, 150);
    private static final Color BORDER_COLOR = new Color(45, 55, 72);
    private static final Color ROW_ALT      = new Color(25, 30, 42);
    private static final Color ROW_NORMAL   = new Color(20, 24, 34);
    private static final Color ROW_SELECTED = new Color(40, 70, 110);

    // Socket connection to the server
    private Socket         socket;
    // Reader for receiving messages from server
    private BufferedReader netIn;
    // Writer for sending messages to server
    private PrintWriter    netOut;
    // Connection status
    private boolean        connected = false;

    // GUI
    private JTextField        ipField, portField;
    private JButton           connectBtn, disconnectBtn, verifyBtn;
    private JLabel            statusDot, statusText;
    private JPanel            fileButtonPanel;
    private JButton           overviewBtn;
    private JTable            productTable;
    private DefaultTableModel tableModel;
    private JTextArea         overviewArea;
    // Main tab panel
    private JTabbedPane       dataTabs;
    private JLabel            rowCountLabel;

    //Constructor to initialize the application window and GUI.
    public InventoryClient() {
        super("Inventory Client  | " + NAME + " ID: " + STUDENT_ID);
        // Apply system look and feel
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        // Build GUI layout
        buildGUI();
        // Window settings
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 640);
        setMinimumSize(new Dimension(760, 480));
        setLocationRelativeTo(null);
        // Show window
        setVisible(true);
    }

    // Builds GUI
    private void buildGUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG_DARK);
        setContentPane(root);

        root.add(buildHeader(),  BorderLayout.NORTH);
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildMain(),    BorderLayout.CENTER);
    }

    // Builds the top header section
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
            new EmptyBorder(12, 20, 12, 20)
        ));

        // Left: title
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        JLabel icon  = new JLabel("◈ ");
        icon.setFont(new Font("Dialog", Font.PLAIN, 20));
        icon.setForeground(ACCENT);
        JLabel title = new JLabel("INVENTORY CLIENT");
        title.setFont(new Font("Dialog", Font.BOLD, 15));
        title.setForeground(TEXT_PRIMARY);
        JLabel sub = new JLabel("   ID: " + STUDENT_ID);
        sub.setFont(new Font("Dialog", Font.PLAIN, 12));
        sub.setForeground(TEXT_MUTED);
        left.add(icon); left.add(title); left.add(sub);
        header.add(left, BorderLayout.WEST);

        // Right: connection controls
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        right.add(makeLabel("SERVER IP"));
        ipField = new JTextField("127.0.0.1", 11);
        styleTextField(ipField);
        right.add(ipField);

        // Port input
        right.add(makeLabel("PORT"));
        portField = new JTextField(String.valueOf(DEFAULT_PORT), 6);
        styleTextField(portField);
        right.add(portField);

        // Create and add buttons
        connectBtn    = makeBtn("Connect",    ACCENT_GREEN);
        disconnectBtn = makeBtn("Disconnect", ACCENT_RED);
        verifyBtn     = makeBtn("Verify ✓",  ACCENT_AMBER);
        disconnectBtn.setEnabled(false);
        verifyBtn    .setEnabled(false);

        right.add(connectBtn);
        right.add(disconnectBtn);
        right.add(verifyBtn);

        // Status
        statusDot  = new JLabel("●");
        statusDot.setFont(new Font("Dialog", Font.PLAIN, 13));
        statusDot.setForeground(ACCENT_RED);
        statusText = new JLabel("OFFLINE");
        statusText.setFont(new Font("Dialog", Font.BOLD, 11));
        statusText.setForeground(ACCENT_RED);
        right.add(Box.createHorizontalStrut(4));
        right.add(statusDot);
        right.add(statusText);

        header.add(right, BorderLayout.EAST);

        // Button Actions
        connectBtn   .addActionListener(e -> connectToServer());
        disconnectBtn.addActionListener(e -> disconnectFromServer());
        verifyBtn    .addActionListener(e -> sendVerify());

        return header;
    }

    // Displays available product categories and overview button
    private JPanel buildSidebar() {
        // Create sidebar panel
        JPanel sidebar = new JPanel(new BorderLayout(0, 0));
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(170, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_COLOR));

        JLabel catLabel = makeLabel("CATEGORIES");
        catLabel.setBorder(new EmptyBorder(14, 14, 8, 14));
        sidebar.add(catLabel, BorderLayout.NORTH);

        fileButtonPanel = new JPanel();
        fileButtonPanel.setLayout(new BoxLayout(fileButtonPanel, BoxLayout.Y_AXIS));
        fileButtonPanel.setBackground(BG_SIDEBAR);
        fileButtonPanel.setBorder(new EmptyBorder(4, 8, 8, 8));
        
        // Scroll pane for category list
        JScrollPane scroll = new JScrollPane(fileButtonPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG_SIDEBAR);
        sidebar.add(scroll, BorderLayout.CENTER);

        // Overview button
        overviewBtn = makeSideBtn("📊  Get Overview", ACCENT);
        // Disabled until connection is established
        overviewBtn.setEnabled(false);
        JPanel bottomWrap = new JPanel(new BorderLayout());
        bottomWrap.setBackground(BG_SIDEBAR);
        bottomWrap.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
            new EmptyBorder(8, 8, 10, 8)
        ));
        bottomWrap.add(overviewBtn);
        sidebar.add(bottomWrap, BorderLayout.SOUTH);

        // Request overview when button is clicked
        overviewBtn.addActionListener(e -> requestOverview());

        return sidebar;
    }

    // Main Content Area
    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0, 0));
        main.setBackground(BG_DARK);

        // Tabbed interface
        dataTabs = new JTabbedPane();
        dataTabs.setBackground(BG_CARD);
        dataTabs.setForeground(TEXT_PRIMARY);
        dataTabs.setFont(new Font("Dialog", Font.BOLD, 12));
        dataTabs.setBorder(null);

        // Tab 1 — Product table
        dataTabs.addTab("  Product Table  ", buildTablePanel());

        // Tab 2 — Overview
        dataTabs.addTab("  Overview  ", buildOverviewPanel());

        main.add(dataTabs, BorderLayout.CENTER);

        // Footer: row count
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 6));
        footer.setBackground(BG_PANEL);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));
        rowCountLabel = new JLabel("No data loaded");
        rowCountLabel.setFont(new Font("Dialog", Font.PLAIN, 11));
        rowCountLabel.setForeground(TEXT_MUTED);
        footer.add(rowCountLabel);
        main.add(footer, BorderLayout.SOUTH);

        return main;
    }

    // Product Table Panel
    private JPanel buildTablePanel() {
        String[] cols = {"Product ID", "Product Name", "Price ($)"};
        
     // Create non-editable table model
        tableModel = new DefaultTableModel(cols, 0) {
            private static final long serialVersionUID = 22215478L;
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        // Create custom styled table
        productTable = new JTable(tableModel) {
            private static final long serialVersionUID = 22215478L;
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (isRowSelected(row)) {
                    c.setBackground(ROW_SELECTED);
                    c.setForeground(TEXT_PRIMARY);
                } else {
                    c.setBackground(row % 2 == 0 ? ROW_NORMAL : ROW_ALT);
                    c.setForeground(col == 2 ? ACCENT_GREEN : TEXT_PRIMARY);
                }
                return c;
            }
        };

        // Table styling
        productTable.setBackground(ROW_NORMAL);
        productTable.setForeground(TEXT_PRIMARY);
        productTable.setGridColor(BORDER_COLOR);
        productTable.setRowHeight(26);
        productTable.setShowGrid(true);
        productTable.setIntercellSpacing(new Dimension(0, 1));
        productTable.getTableHeader().setReorderingAllowed(false);
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setFont(new Font("Dialog", Font.PLAIN, 13));
        productTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        // Header style
        JTableHeader th = productTable.getTableHeader();
        th.setBackground(BG_CARD);
        th.setForeground(TEXT_MUTED);
        th.setFont(new Font("Dialog", Font.BOLD, 11));
        th.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        // Right-align price
        DefaultTableCellRenderer rightAlign = new DefaultTableCellRenderer();
        rightAlign.setHorizontalAlignment(SwingConstants.RIGHT);
        productTable.getColumnModel().getColumn(2).setCellRenderer(rightAlign);

        // Scroll pane setup
        JScrollPane scroll = new JScrollPane(productTable);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(ROW_NORMAL);
        scroll.setBackground(BG_DARK);

        // Main panel containing the table
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }
    
    // Overview panel - Displays inventory statistics and summary
    private JPanel buildOverviewPanel() {
    	// Create text area for overview data
        overviewArea = new JTextArea();
        // Make text area read-only
        overviewArea.setEditable(false);
        overviewArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        overviewArea.setBackground(new Color(10, 12, 18));
        overviewArea.setForeground(ACCENT_GREEN);
        overviewArea.setCaretColor(ACCENT_GREEN);
        overviewArea.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Scroll pane setup
        JScrollPane scroll = new JScrollPane(overviewArea);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(new Color(10, 12, 18));

        // Main overview panel
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // Sidebar category buttons
    private void populateFileButtons(String[] files) {
    	// Remove previous buttons
        fileButtonPanel.removeAll();
        String[] icons = {"💻", "👕", "🛒", "📚"};
        int i = 0;
        // Create button for each file
        for (String file : files) {
        	// Skip empty file names
            if (file.isEmpty()) continue;
            // Remove .txt extension and add icon
            String label = (i < icons.length ? icons[i] + "  " : "") + file.replace(".txt", "");
            // Create sidebar button
            JButton btn = makeSideBtn(label, TEXT_PRIMARY);
            // Store trimmed filename
            String finalFile = file.trim();
            // Request file data when clicked
            btn.addActionListener(e -> requestFile(finalFile));
            // Add spacing and button
            fileButtonPanel.add(Box.createVerticalStrut(4));
            fileButtonPanel.add(btn);
            i++;
        }
        // Refresh sidebar panel
        fileButtonPanel.revalidate();
        fileButtonPanel.repaint();
    }

    // Creates custom sidebar button
    private JButton makeSideBtn(String text, Color fg) {
        JButton btn = new JButton(text) {
            private static final long serialVersionUID = 1L;
            // Custom button painting
            @Override protected void paintComponent(Graphics g2) {
                Graphics2D g = (Graphics2D) g2.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = (getModel().isRollover() || getModel().isPressed())
                    ? new Color(40, 50, 70) : BG_SIDEBAR;
                g.setColor(bg);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g.dispose();
                super.paintComponent(g2);
            }
        };
        // Button styling
        btn.setForeground(fg);
        btn.setFont(new Font("Dialog", Font.PLAIN, 13));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        // Hand cursor on hover
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 10, 8, 10));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
    }

    // Style helpers
    private JLabel makeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Dialog", Font.BOLD, 10));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    // Styles text fields
    private void styleTextField(JTextField f) {
        f.setBackground(BG_DARK);
        f.setForeground(TEXT_PRIMARY);
        f.setCaretColor(ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            new EmptyBorder(5, 8, 5, 8)
        ));
        // Monospaced font for cleaner input display
        f.setFont(new Font("Monospaced", Font.PLAIN, 12));
    }

    // Creates custom styled buttons - Connect / Disconnect / Verify buttons
    private JButton makeBtn(String text, Color fg) {
        JButton btn = new JButton(text) {
            private static final long serialVersionUID = 1L;
            @Override protected void paintComponent(Graphics g2) {
                Graphics2D g = (Graphics2D) g2.create();
                // Enable smooth rendering
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = isEnabled()
                    ? (getModel().isPressed() ? fg.darker().darker() : getModel().isRollover() ? fg.darker() : BG_DARK)
                    : BG_PANEL;
                g.setColor(base);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g.setColor(isEnabled() ? fg : TEXT_MUTED);
                g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 6, 6);
                g.dispose();
                super.paintComponent(g2);
            }
        };
        // Button styling
        btn.setForeground(fg);
        btn.setFont(new Font("Dialog", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        return btn;
    }

    // Connects client to inventory server
    private void connectToServer() {
    	// Read IP address
        String ip = ipField.getText().trim();
        int port;
        // Validate port number
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) { showError("Invalid port number."); return; }

        // Run network operations on separate thread
        new Thread(() -> {
            try {
                socket = new Socket(ip, port);
                netIn  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                netOut = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
                connected = true;
                // Update GUI after successful connection
                SwingUtilities.invokeLater(() -> {
                    statusDot .setForeground(ACCENT_GREEN);
                    statusText.setForeground(ACCENT_GREEN);
                    statusText.setText("ONLINE");
                    connectBtn   .setEnabled(false);
                    disconnectBtn.setEnabled(true);
                    verifyBtn    .setEnabled(true);
                    overviewBtn  .setEnabled(true);
                });
                // Receive file list from server
                String response = netIn.readLine();
                if (response != null && response.startsWith("FILELIST:")) {
                    String[] files = response.substring(9).split(";");
                    SwingUtilities.invokeLater(() -> populateFileButtons(files));
                }
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> showError("Cannot connect: " + ex.getMessage()));
            }
        }).start();
    }

    // Disconnects client from server
    private void disconnectFromServer() {
        // Stop if already disconnected
        if (!connected) return;
        // Run disconnection in separate thread
        new Thread(() -> {
            try { if (netOut != null) netOut.println("DISCONNECT"); if (socket != null) socket.close(); }
            catch (IOException ignored) {}
            // Update connection state
            connected = false;
            // Update GUI after disconnecting
            SwingUtilities.invokeLater(() -> {
                statusDot .setForeground(ACCENT_RED);
                statusText.setForeground(ACCENT_RED);
                statusText.setText("OFFLINE");
                connectBtn   .setEnabled(true);
                disconnectBtn.setEnabled(false);
                verifyBtn    .setEnabled(false);
                overviewBtn  .setEnabled(false);
                fileButtonPanel.removeAll();
                fileButtonPanel.revalidate();
                fileButtonPanel.repaint();
                tableModel.setRowCount(0);
                overviewArea.setText("");
                rowCountLabel.setText("No data loaded");
            });
        }).start();
    }

    // Requests selected product file from server
    private void requestFile(String fileName) {
        // Stop if not connected
        if (!connected) return;
        new Thread(() -> {
            // Send GET request to server
            netOut.println("GET:" + fileName);
            // Store product rows
            List<String[]> rows = new ArrayList<>();
            try {
                String line; boolean first = true;
                // Read server response
                while ((line = netIn.readLine()) != null) {
                    // End of file data
                    if (line.equals("END")) break;
                    // Handle server error
                    if (line.startsWith("ERROR:")) { final String err = line.substring(6); SwingUtilities.invokeLater(() -> showError(err)); return; }
                    // Handle product data
                    if (line.startsWith("DATA:")) {
                        String data = line.substring(5);
                        // Skip first row if it contains headers
                        if (first) { first = false; continue; }
                        // Split into 3 columns
                        String[] parts = data.split(",", 3);
                        // Add valid row
                        if (parts.length == 3) rows.add(new String[]{parts[0].trim(), parts[1].trim(), parts[2].trim()});
                    }
                }
            } catch (IOException ex) { SwingUtilities.invokeLater(() -> showError("Network error: " + ex.getMessage())); return; }
            // Update table with received data
            SwingUtilities.invokeLater(() -> {
                tableModel.setRowCount(0);
                for (String[] row : rows) tableModel.addRow(row);
                dataTabs.setSelectedIndex(0);
                rowCountLabel.setText(rows.size() + " products loaded  |  " + fileName.replace(".txt",""));
            });
        }).start();
    }

    // Requests overview statistics from server
    private void requestOverview() {
    	// Stop if not connected
        if (!connected) return;
        new Thread(() -> {
        	// Send OVERVIEW request
            netOut.println("OVERVIEW");
            StringBuilder sb = new StringBuilder();
            try {
                String line;
                // Read overview data
                while ((line = netIn.readLine()) != null) {
                    if (line.equals("END")) break;
                    // Append overview text
                    if (line.startsWith("DATA:")) sb.append(line.substring(5)).append("\n");
                }
            } catch (IOException ex) { SwingUtilities.invokeLater(() -> showError("Network error: " + ex.getMessage())); return; }
            // Final overview result
            final String result = sb.toString();
            // Display overview in overview tab
            SwingUtilities.invokeLater(() -> { overviewArea.setText(result); dataTabs.setSelectedIndex(1); });
        }).start();
    }

    // Displays verification hash and client info
    private void sendVerify() {
        // Stop if not connected
        if (!connected) return;
        new Thread(() -> {
            // Send verify request
            netOut.println("VERIFY");
            try {
                String line = netIn.readLine();
                // Check verify response
                if (line != null && line.startsWith("VERIFY:")) {
                    // Extract hash value
                	String hash = line.substring(7);
                    // Show verification popup
                	SwingUtilities.invokeLater(() -> {
                        JPanel msg = new JPanel(new GridLayout(3, 2, 8, 6));
                        msg.setBackground(BG_CARD);
                        msg.setBorder(new EmptyBorder(10, 10, 10, 10));
                        // Add verification details
                        addVerifyRow(msg, "Student ID",  STUDENT_ID);
                        addVerifyRow(msg, "Active Port", portField.getText());
                        addVerifyRow(msg, "Verify Hash", hash);
                        JOptionPane.showMessageDialog(InventoryClient.this, msg, "Verification Result", JOptionPane.PLAIN_MESSAGE);
                    });
                }
            } catch (IOException ex) { SwingUtilities.invokeLater(() -> showError("Verify failed: " + ex.getMessage())); }
        }).start();
    }

    // Adds one row to verification popup
    private void addVerifyRow(JPanel p, String label, String value) {
        JLabel l = new JLabel(label + ":");
        l.setFont(new Font("Dialog", Font.BOLD, 12));
        l.setForeground(TEXT_MUTED);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Monospaced", Font.BOLD, 13));
        v.setForeground(ACCENT);
        p.add(l); p.add(v);
    }

    // Displays error popup dialog
    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // Main method - Launches Inventory Client application
    public static void main(String[] args) { SwingUtilities.invokeLater(InventoryClient::new); }
}
