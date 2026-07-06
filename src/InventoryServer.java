import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.geom.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

/**
 * InventoryServer - Distributed Inventory Management System
 *
 * Personalization:
 * 	 Name       : Faizah
 *   Student ID : 22215478
 *   Default Port: 5000 + (5478 % 1000) = 5478
 *   Digit sum   : 2+2+2+1+5+4+7+8 = 31
 *   Verify hash : (31 * 5478) % 1000 = 818
 *
 * Author: Student 22215478
 */
public class InventoryServer extends JFrame {

	// Unique ID for serialization
    private static final long serialVersionUID = 22215478L;

    // Personalization constants
    private static final String STUDENT_ID   = "22215478";
    private static final String STUDENT_NAME = "Faizah";
    private static final int    DEFAULT_PORT = 5478;
    private static final int    DIGIT_SUM    = 31;

    // Theme colors
    private static final Color BG_DARK      = new Color(15, 17, 23);
    private static final Color BG_PANEL     = new Color(22, 26, 35);
    private static final Color BG_CARD      = new Color(30, 35, 48);
    private static final Color ACCENT       = new Color(99, 179, 237);
    private static final Color ACCENT_GREEN = new Color(72, 199, 142);
    private static final Color ACCENT_RED   = new Color(252, 100, 100);
    private static final Color TEXT_PRIMARY = new Color(226, 232, 240);
    private static final Color TEXT_MUTED   = new Color(113, 128, 150);
    private static final Color BORDER_COLOR = new Color(45, 55, 72);
    private static final Color LOG_BG       = new Color(10, 12, 18);
    private static final Color LOG_FG       = new Color(72, 199, 142);

    // Data constants
    // Folder containing inventory files
    private static final String   DATA_DIR    = "data";
    // File used after merging inventories
    private static final String   MERGED_FILE = "data/MergedInventory.txt";
    // Inventory category files
    private static final String[] CATEGORIES  = {"Electronics.txt","Clothing.txt","Groceries.txt","Books.txt"};

    // GUI components
    private JTextField portField;
    private JButton    startBtn, stopBtn, clearLogBtn;
    private JLabel     statusDot, statusText, ipValueLabel;
    private JTextArea  logArea;

    // Server state
    private ServerSocket    serverSocket;
    private boolean         running = false;
    // Thread pool for connected clients
    private ExecutorService clientPool;
    // Thread pool for merge operations
    private ExecutorService mergePool;

    // Constructor to initialize server window
    public InventoryServer() {
        super("Inventory Server  | " + STUDENT_NAME + " ID: " + STUDENT_ID);
        // Apply system look and feel
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        // Build GUI
        buildGUI();
        // Close program when window closes
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(720, 560);
        setMinimumSize(new Dimension(600, 420));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // GUI 
    private void buildGUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG_DARK);
        setContentPane(root);

        // Add GUI sections
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
    }

    // Creates top header section
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
            new EmptyBorder(14, 20, 14, 20)
        ));

        // Left: title
        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titlePanel.setOpaque(false);
        JLabel icon  = new JLabel("⬡ ");
        icon.setFont(new Font("Dialog", Font.PLAIN, 22));
        icon.setForeground(ACCENT);
        JLabel title = new JLabel("INVENTORY SERVER");
        title.setFont(new Font("Dialog", Font.BOLD, 16));
        title.setForeground(TEXT_PRIMARY);
        JLabel sub = new JLabel("   ID: " + STUDENT_ID);
        sub.setFont(new Font("Dialog", Font.PLAIN, 12));
        sub.setForeground(TEXT_MUTED);
        // Add components to title panel
        titlePanel.add(icon); titlePanel.add(title); titlePanel.add(sub);
        header.add(titlePanel, BorderLayout.WEST);

        // Right: status pill
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        statusPanel.setOpaque(false);
        // Status dot indicator
        statusDot  = new JLabel("●");
        statusDot.setFont(new Font("Dialog", Font.PLAIN, 14));
        statusDot.setForeground(ACCENT_RED);
        statusText = new JLabel("OFFLINE");
        statusText.setFont(new Font("Dialog", Font.BOLD, 12));
        statusText.setForeground(ACCENT_RED);
        // Add status components
        statusPanel.add(statusDot); statusPanel.add(statusText);
        header.add(statusPanel, BorderLayout.EAST);

        return header;
    }

    // Creates center section
    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setBackground(BG_DARK);
        center.setBorder(new EmptyBorder(16, 16, 0, 16));

        center.add(buildConfigCard(), BorderLayout.NORTH);
        center.add(buildLogCard(),    BorderLayout.CENTER);

        return center;
    }

 // Creates configuration card
    private JPanel buildConfigCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            new EmptyBorder(14, 18, 14, 18)
        ));

        // Layout constraints
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0, 10, 0, 10);
        g.fill   = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        // IP row
        g.gridx = 0; g.gridy = 0;
        card.add(makeLabel("IP ADDRESS", true), g);
        // Display local IP address
        ipValueLabel = new JLabel(getLocalIP());
        ipValueLabel.setFont(new Font("Monospaced", Font.BOLD, 14));
        // Add IP value label
        ipValueLabel.setForeground(ACCENT);
        g.gridx = 1; card.add(ipValueLabel, g);

        // Separator
        g.gridx = 2; g.gridy = 0;
        JSeparator sep = new JSeparator(JSeparator.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 32));
        sep.setForeground(BORDER_COLOR);
        card.add(sep, g);

        // Port row
        g.gridx = 3; card.add(makeLabel("PORT", true), g);
        // Port input field
        portField = new JTextField(String.valueOf(DEFAULT_PORT), 7);
        styleTextField(portField);
        g.gridx = 4; card.add(portField, g);

        // Start and Stop buttons
        startBtn = makeActionButton("▶  START", ACCENT_GREEN, BG_DARK);
        stopBtn  = makeActionButton("■  STOP",  ACCENT_RED,   BG_DARK);
        // Stop button disabled initially
        stopBtn.setEnabled(false);
        g.gridx = 5; g.insets = new Insets(0, 16, 0, 4); card.add(startBtn, g);
        g.gridx = 6; g.insets = new Insets(0, 4, 0, 0);  card.add(stopBtn,  g);

        // Button actions
        startBtn.addActionListener(e -> startServer());
        stopBtn .addActionListener(e -> stopServer());

        return card;
    }

    // Creates activity log card
    private JPanel buildLogCard() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            new EmptyBorder(12, 14, 12, 14)
        ));

        // Log header
        JPanel logHeader = new JPanel(new BorderLayout());
        logHeader.setOpaque(false);
        JLabel logTitle = makeLabel("ACTIVITY LOG", true);
        logHeader.add(logTitle, BorderLayout.WEST);
        card.add(logHeader, BorderLayout.NORTH);

        // Log area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(LOG_BG);
        logArea.setForeground(LOG_FG);
        logArea.setCaretColor(LOG_FG);
        logArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        // Enable line wrapping
        logArea.setLineWrap(true);

        // Scroll pane for log area
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scroll.getViewport().setBackground(LOG_BG);
        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    // Creates footer section
    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        footer.setBackground(BG_DARK);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        // Clear log button
        clearLogBtn = makeActionButton("Clear Log", TEXT_MUTED, BG_PANEL);
        footer.add(clearLogBtn);
        // Clear log area when clicked
        clearLogBtn.addActionListener(e -> logArea.setText(""));

        return footer;
    }

    // Creates styled labels
    private JLabel makeLabel(String text, boolean caps) {
        JLabel l = new JLabel(caps ? text : text);
        l.setFont(new Font("Dialog", Font.BOLD, 11));
        l.setForeground(TEXT_MUTED);
        return l;
    }

    // Styles text fields - port input fields
    private void styleTextField(JTextField f) {
        f.setBackground(BG_DARK);
        f.setForeground(TEXT_PRIMARY);
        f.setCaretColor(ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            new EmptyBorder(5, 8, 5, 8)
        ));
        // Monospaced font
        f.setFont(new Font("Monospaced", Font.PLAIN, 13));
    }

    // Button factory for Start/Stop/Clear actions
    private JButton makeActionButton(String text, Color fg, Color bg) {
        JButton btn = new JButton(text) {
            private static final long serialVersionUID = 1L;
            @Override protected void paintComponent(Graphics g2) {
                Graphics2D g = (Graphics2D) g2.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Button color states
                if (getModel().isPressed()) {
                    g.setColor(fg.darker().darker());
                } else if (getModel().isRollover()) {
                    g.setColor(fg.darker());
                } else {
                    g.setColor(isEnabled() ? bg : BG_PANEL);
                }
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g.setColor(isEnabled() ? fg : TEXT_MUTED);
                g.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 6, 6);
                g.dispose();
                super.paintComponent(g2);
            }
        };
        btn.setForeground(fg);
        btn.setFont(new Font("Dialog", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));
        return btn;
    }

    // Start server + accept clients 
    private void startServer() {
        int port;
        // Validate port input
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid port number.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // Thread pools for handling clients + file merging tasks
        clientPool = Executors.newCachedThreadPool();
        mergePool  = Executors.newFixedThreadPool(4);
        try {
            serverSocket = new ServerSocket(port);
            running = true;
        } catch (IOException ex) {
            log("ERROR: Cannot bind to port " + port + " — " + ex.getMessage());
            return;
        }
        // Log startup info
        log("Server started by " + STUDENT_NAME + " (ID: " + STUDENT_ID + ")");
        log("Server started on port " + port);
        // Update UI
        SwingUtilities.invokeLater(() -> {
            statusDot .setForeground(ACCENT_GREEN);
            statusText.setForeground(ACCENT_GREEN);
            statusText.setText("ONLINE");
            startBtn.setEnabled(false);
            stopBtn .setEnabled(true);
            portField.setEditable(false);
        });
        // Accept clients loop (background thread)
        Thread acceptThread = new Thread(() -> {
            while (running) {
                try {
                    Socket client = serverSocket.accept();
                    log("Client connected from " + client.getInetAddress().getHostAddress());
                    clientPool.submit(new ClientHandler(client, port));
                } catch (IOException ex) {
                    if (running) log("Socket error: " + ex.getMessage());
                }
            }
        });
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    // Stop server safely
    private void stopServer() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
        if (clientPool != null) clientPool.shutdownNow();
        if (mergePool  != null) mergePool .shutdownNow();
        log("Server stopped");
        SwingUtilities.invokeLater(() -> {
            statusDot .setForeground(ACCENT_RED);
            statusText.setForeground(ACCENT_RED);
            statusText.setText("OFFLINE");
            startBtn.setEnabled(true);
            stopBtn .setEnabled(false);
            portField.setEditable(true);
        });
    }
    // Get local machine IP
    private String getLocalIP() {
        try { return InetAddress.getLocalHost().getHostAddress(); }
        catch (UnknownHostException e) { return "Unknown"; }
    }

    // Append log messages to UI
    void log(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss").format(new Date());
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + ts + "]  " + msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // Merge inventory files + compute stats
    String computeOverview(int activePort) {
    	// Store best version of each product
        ConcurrentHashMap<String, String[]> merged = new ConcurrentHashMap<>();
        List<Future<?>> futures = new ArrayList<>();
        // Read each category file in parallel
        for (String cat : CATEGORIES) {
            futures.add(mergePool.submit(() -> {
                File f = new File(DATA_DIR, cat);
                if (!f.exists()) return;
                try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                    String line; br.readLine(); // skip header
                    while ((line = br.readLine()) != null) {
                        String[] parts = line.split(",", 3);
                        if (parts.length < 3) continue;
                        String pid = parts[0].trim(), name = parts[1].trim(), priceStr = parts[2].trim();
                        try {
                            merged.merge(name, new String[]{pid, priceStr}, (ex, in) -> {
                                double ep = Double.parseDouble(ex[1]), np = Double.parseDouble(in[1]);
                                // Keep higher price version
                                return np > ep ? in : ex;
                            });
                        } catch (NumberFormatException ignored) {}
                    }
                } catch (IOException e) { log("Error reading " + cat + ": " + e.getMessage()); }
            }));
        }
        // Wait for all threads
        for (Future<?> fut : futures) {
            try { fut.get(); } catch (Exception e) { log("Thread error: " + e.getMessage()); }
        }
        // Save merged file
        try (PrintWriter pw = new PrintWriter(new FileWriter(MERGED_FILE))) {
            pw.println("ProductID, ProductName, Price");
            for (Map.Entry<String, String[]> entry : merged.entrySet())
                pw.println(entry.getValue()[0] + ", " + entry.getKey() + ", " + entry.getValue()[1]);
        } catch (IOException e) { log("Error writing MergedInventory: " + e.getMessage()); }

        // Compute stats
        double sum = 0, highest = Double.MIN_VALUE, lowest = Double.MAX_VALUE;
        String highName = "", lowName = ""; int count = 0;
        for (Map.Entry<String, String[]> entry : merged.entrySet()) {
            try {
                double p = Double.parseDouble(entry.getValue()[1]);
                sum += p; count++;
                if (p > highest) { highest = p; highName = entry.getKey(); }
                if (p < lowest)  { lowest  = p; lowName  = entry.getKey(); }
            } catch (NumberFormatException ignored) {}
        }
        double avg = count > 0 ? sum / count : 0;
        return String.format(
            "=== Inventory Overview ===\nTotal unique products : %d\nAverage price         : $%.2f\nHighest price         : $%.2f (%s)\nLowest price          : $%.2f (%s)\n",
            count, avg, highest, highName, lowest, lowName);
    }

    // ClientHandler: handles each connected client
    private class ClientHandler implements Runnable {
        private static final long serialVersionUID = 22215478L;
        private final Socket socket;
        private final int    activePort;
        ClientHandler(Socket socket, int activePort) { this.socket = socket; this.activePort = activePort; }

        @Override public void run() {
            try (
                BufferedReader in  = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter    out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true)
            ) {
                // Send available category list to client
                log("Sending file list to " + socket.getInetAddress().getHostAddress());
                StringBuilder fl = new StringBuilder("FILELIST:");
                for (String cat : CATEGORIES) fl.append(cat).append(";");
                out.println(fl);

                String request;
                // Main request loop
                while ((request = in.readLine()) != null) {
                    request = request.trim();
                    //FILE REQUEST
                    if (request.startsWith("GET:")) {
                        String fn = request.substring(4).trim();
                        log("Client requested file " + fn);
                        sendFile(out, fn);
                    } 
                    // OVERVIEW REQUEST
                    else if (request.equals("OVERVIEW")) {
                        log("Client requested overview");
                        String ov = computeOverview(activePort);
                        for (String line : ov.split("\n")) out.println("DATA:" + line);
                        out.println("END");
                    } 
                    // VERIFY REQUEST
                    else if (request.equals("VERIFY")) {
                        long hash = ((long) DIGIT_SUM * activePort) % 1000;
                        log("VERIFY request — sending hash " + hash);
                        out.println("VERIFY:" + hash);
                    } 
                    // DISCONNECT REQUEST
                    else if (request.equals("DISCONNECT")) {
                        log("Client disconnected from " + socket.getInetAddress().getHostAddress());
                        break;
                    }
                }
            } catch (IOException e) { if (running) log("Client error: " + e.getMessage()); }
            finally { try { socket.close(); } catch (IOException ignored) {} }
        }

        // Send a file to client
        private void sendFile(PrintWriter out, String fileName) {
        	// Validate file exists in allowed categories
        	boolean allowed = false;
            for (String cat : CATEGORIES) if (cat.equals(fileName)) { allowed = true; break; }
            if (!allowed) { out.println("ERROR:File not found"); out.println("END"); return; }
            File f = new File(DATA_DIR, fileName);
            if (!f.exists()) { out.println("ERROR:File not found on server"); out.println("END"); return; }
            // Stream file contents line by line
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                while ((line = br.readLine()) != null) out.println("DATA:" + line);
                out.println("END");
            } catch (IOException e) { out.println("ERROR:" + e.getMessage()); out.println("END"); }
        }
    }

    public static void main(String[] args) { SwingUtilities.invokeLater(InventoryServer::new); }
}
