package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class ClientGUI extends JFrame {
    private static final Color BG_BODY = new Color(11, 15, 25);      
    private static final Color BG_SIDE = new Color(17, 24, 39);      
    private static final Color BG_CARD = new Color(31, 41, 55);      
    private static final Color ACCENT_PRIMARY = new Color(99, 102, 241); 
    private static final Color ACCENT_SECONDARY = new Color(139, 92, 246);
    private static final Color TEXT_PRIMARY = new Color(243, 244, 246);
    private static final Color TEXT_SECONDARY = new Color(156, 163, 175);
    private static final Color STATUS_ONLINE = new Color(34, 197, 94);
    
    private final JPanel messagesContainer;
    private final JTextField inputField;
    private final JButton sendButton;
    private final JButton attachButton;
    private final JLabel statusLabel;
    private final DefaultListModel<String> usersModel;
    private final JList<String> usersList;
    private final JScrollPane scrollPane;
    private final MessageSender messageSender;
    private final Map<String, Color> userColors = new HashMap<>();
    private String currentUsername;

    public ClientGUI(MessageSender messageSender) {
        this.messageSender = messageSender;
        
        setTitle("Luma");
        setSize(1100, 750);
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BG_BODY);

        // Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(BG_SIDE);
        sidebar.setPreferredSize(new Dimension(280, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(45, 55, 72)));

        JLabel sideTitle = new JLabel("CHANNELS");
        sideTitle.setBorder(new EmptyBorder(25, 25, 15, 25));
        sideTitle.setForeground(TEXT_SECONDARY);
        sideTitle.setFont(new Font("SansSerif", Font.BOLD, 12));

        usersModel = new DefaultListModel<>();
        usersList = new JList<>(usersModel);
        usersList.setBackground(BG_SIDE);
        usersList.setFixedCellHeight(60);
        usersList.setCellRenderer(new UserRenderer());
        
        JScrollPane sidebarScroll = new JScrollPane(usersList);
        sidebarScroll.setBorder(null);
        sidebarScroll.setOpaque(false);
        sidebarScroll.getViewport().setOpaque(false);
        sidebar.add(sideTitle, BorderLayout.NORTH);
        sidebar.add(sidebarScroll, BorderLayout.CENTER);
        mainPanel.add(sidebar, BorderLayout.WEST);

        // Content Area
        JPanel contentArea = new JPanel(new BorderLayout());
        contentArea.setOpaque(false);

        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(BG_SIDE);
        topBar.setPreferredSize(new Dimension(0, 70));
        topBar.setBorder(new EmptyBorder(0, 30, 0, 30));
        JLabel title = new JLabel("LUMA");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(TEXT_PRIMARY);
        statusLabel = new JLabel("Connecting...");
        statusLabel.setForeground(TEXT_SECONDARY);
        topBar.add(title, BorderLayout.WEST);
        topBar.add(statusLabel, BorderLayout.EAST);
        contentArea.add(topBar, BorderLayout.NORTH);

        // Messages
        messagesContainer = new JPanel();
        messagesContainer.setLayout(new BoxLayout(messagesContainer, BoxLayout.Y_AXIS));
        messagesContainer.setBackground(BG_BODY);
        messagesContainer.setBorder(new EmptyBorder(30, 30, 30, 30));

        scrollPane = new JScrollPane(messagesContainer);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getVerticalScrollBar().setUI(new CustomScrollBarUI());
        contentArea.add(scrollPane, BorderLayout.CENTER);

        // Bottom Bar
        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.setOpaque(false);
        bottomWrapper.setBorder(new EmptyBorder(0, 30, 30, 30));

        JPanel inputBar = new JPanel(new BorderLayout(15, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2.dispose();
            }
        };
        inputBar.setOpaque(false);
        inputBar.setPreferredSize(new Dimension(0, 60));
        inputBar.setBorder(new EmptyBorder(0, 15, 0, 15));

        attachButton = new JButton("+");
        attachButton.setFont(new Font("SansSerif", Font.BOLD, 24));
        attachButton.setForeground(TEXT_SECONDARY);
        attachButton.setContentAreaFilled(false);
        attachButton.setBorderPainted(false);
        attachButton.setFocusPainted(false);
        attachButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        inputField = new JTextField();
        inputField.setBackground(BG_CARD);
        inputField.setForeground(TEXT_PRIMARY);
        inputField.setCaretColor(ACCENT_PRIMARY);
        inputField.setBorder(null);

        sendButton = new JButton("Send") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_PRIMARY, getWidth(), 0, ACCENT_SECONDARY));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        sendButton.setForeground(Color.WHITE);
        sendButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        sendButton.setContentAreaFilled(false);
        sendButton.setBorderPainted(false);
        sendButton.setFocusPainted(false);
        sendButton.setPreferredSize(new Dimension(100, 36));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 12));
        leftActions.setOpaque(false);
        leftActions.add(attachButton);
        
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 12));
        rightActions.setOpaque(false);
        rightActions.add(sendButton);

        inputBar.add(leftActions, BorderLayout.WEST);
        inputBar.add(inputField, BorderLayout.CENTER);
        inputBar.add(rightActions, BorderLayout.EAST);
        bottomWrapper.add(inputBar, BorderLayout.CENTER);
        contentArea.add(bottomWrapper, BorderLayout.SOUTH);

        mainPanel.add(contentArea, BorderLayout.CENTER);
        add(mainPanel);

        // Listeners
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
        attachButton.addActionListener(e -> selectAndSendFile());

        setVisible(true);
        SwingUtilities.invokeLater(inputField::requestFocusInWindow);
    }

    public void appendMessage(String raw) {
        SwingUtilities.invokeLater(() -> {
            String time = "Now";
            String sender = "System";
            String content = raw;
            boolean self = false;

            if (raw.contains("[") && raw.contains("]")) {
                int firstClose = raw.indexOf("]");
                time = raw.substring(1, firstClose);
                String rest = raw.substring(firstClose + 1).trim();
                if (rest.startsWith("[")) {
                    int userEnd = rest.indexOf("]");
                    if (userEnd != -1) {
                        sender = rest.substring(1, userEnd);
                        content = rest.substring(userEnd + 1).trim();
                    }
                }
            }

            if (currentUsername != null && sender.equalsIgnoreCase(currentUsername)) self = true;

            MessageItem item = new MessageItem(sender, content, time, self);
            messagesContainer.add(item);
            messagesContainer.add(Box.createVerticalStrut(20));
            messagesContainer.revalidate();
            
            SwingUtilities.invokeLater(() -> {
                JScrollBar bar = scrollPane.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            });
        });
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            messageSender.send(text);
            inputField.setText("");
        }
    }

    private void selectAndSendFile() {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            messageSender.sendFile(fc.getSelectedFile());
        }
    }

    public void setChatTitle(String name) {
        this.currentUsername = name;
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("Active as " + name);
            statusLabel.setForeground(STATUS_ONLINE);
        });
    }

    public void updateUsers(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            usersModel.clear();
            for (String u : users) usersModel.addElement(u);
        });
    }

    public String promptForUsername(String prompt) {
        return (String) JOptionPane.showInputDialog(this, prompt, "Luma", JOptionPane.PLAIN_MESSAGE);
    }

    public boolean promptFileDownload(String name, long size) {
        int r = JOptionPane.showConfirmDialog(this, "Accept " + name + " (" + (size/1024) + " KB)?", "File", JOptionPane.YES_NO_OPTION);
        return r == JOptionPane.YES_OPTION;
    }

    public void showError(String m) {
        JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public void setInputEnabled(boolean e) {
        inputField.setEnabled(e);
        sendButton.setEnabled(e);
    }

    private class MessageItem extends JPanel {
        public MessageItem(String sender, String text, String time, boolean self) {
            setOpaque(false);
            setLayout(new BorderLayout());

            JPanel avatar = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(getUserColor(sender));
                    g2.fillOval(0, 0, 36, 36);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                    String initial = sender.isEmpty() ? "?" : sender.substring(0, 1).toUpperCase();
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initial, (36 - fm.stringWidth(initial)) / 2, (36 + fm.getAscent() - 4) / 2);
                    g2.dispose();
                }
            };
            avatar.setPreferredSize(new Dimension(36, 36));
            avatar.setOpaque(false);

            JPanel bubble = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(self ? ACCENT_PRIMARY : BG_CARD);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                    g2.dispose();
                }
            };
            bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
            bubble.setBorder(new EmptyBorder(12, 16, 12, 16));
            bubble.setOpaque(false);

            JLabel sl = new JLabel(sender + "  " + time);
            sl.setFont(new Font("SansSerif", Font.BOLD, 11));
            sl.setForeground(self ? new Color(200, 200, 255) : TEXT_SECONDARY);
            bubble.add(sl);
            bubble.add(Box.createVerticalStrut(4));

            JLabel cl = new JLabel("<html><p style='width: 300px'>" + text.replace("\n", "<br>") + "</p></html>");
            cl.setForeground(TEXT_PRIMARY);
            bubble.add(cl);

            JPanel wrapper = new JPanel(new FlowLayout(self ? FlowLayout.RIGHT : FlowLayout.LEFT, 12, 0));
            wrapper.setOpaque(false);
            if (!self) wrapper.add(avatar);
            wrapper.add(bubble);
            if (self) wrapper.add(avatar);
            add(wrapper);
        }
    }

    private class UserRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object val, int idx, boolean sel, boolean focus) {
            String name = (String) val;
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 12));
            p.setOpaque(sel);
            p.setBackground(new Color(99, 102, 241, 40));

            JPanel av = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(getUserColor(name));
                    g2.fillOval(0, 0, 32, 32);
                    g2.dispose();
                }
            };
            av.setPreferredSize(new Dimension(32, 32));
            av.setOpaque(false);

            JLabel nl = new JLabel(name);
            nl.setForeground(sel ? TEXT_PRIMARY : TEXT_SECONDARY);
            p.add(av);
            p.add(nl);
            return p;
        }
    }

    private Color getUserColor(String name) {
        Color[] colors = {new Color(239, 68, 68), new Color(16, 185, 129), new Color(59, 130, 246), new Color(139, 92, 246)};
        return colors[Math.abs(name.hashCode()) % colors.length];
    }

    private class CustomScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            g.setColor(new Color(255, 255, 255, 20));
            g.fillRoundRect(r.x + 3, r.y + 3, r.width - 6, r.height - 6, 8, 8);
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {}
        @Override protected JButton createDecreaseButton(int o) { return createZero(); }
        @Override protected JButton createIncreaseButton(int o) { return createZero(); }
        private JButton createZero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0,0)); return b; }
    }

    @FunctionalInterface
    public interface MessageSender {
        void send(String message);
        default void sendFile(java.io.File file) {}
    }
}
