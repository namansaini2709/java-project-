package client;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class ClientGUI extends JFrame {
    private static final Color BACKGROUND = new Color(245, 247, 250);
    private static final Color PANEL_BACKGROUND = new Color(255, 255, 255);
    private static final Color BORDER_COLOR = new Color(214, 220, 229);
    private static final Color TEXT_COLOR = new Color(34, 42, 53);
    private static final Color SUBTLE_TEXT = new Color(97, 108, 125);
    private static final Color ACCENT = new Color(32, 106, 196);
    private static final Color SERVER_COLOR = new Color(14, 110, 95);
    private static final Color DM_COLOR = new Color(126, 62, 168);

    private final JTextPane chatPane;
    private final StyledDocument chatDocument;
    private final JTextField inputField;
    private final JButton sendButton;
    private final JLabel statusLabel;
    private final JLabel hintLabel;
    private final JLabel usersLabel;
    private final JList<String> usersList;
    private final DefaultListModel<String> usersModel;
    private final MessageSender messageSender;
    private String currentUsername;

    public ClientGUI(MessageSender messageSender) {
        this.messageSender = messageSender;
        applySystemLookAndFeel();

        setTitle("Java Chat App");
        setSize(720, 520);
        setMinimumSize(new Dimension(560, 420));
        setLocationByPlatform(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BACKGROUND);

        JPanel headerPanel = new JPanel(new BorderLayout(12, 0));
        headerPanel.setBackground(PANEL_BACKGROUND);
        headerPanel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel titleLabel = new JLabel("Java Chat");
        titleLabel.setFont(new Font(selectSansFont(), Font.BOLD, 20));
        titleLabel.setForeground(TEXT_COLOR);

        statusLabel = new JLabel("Connecting...");
        statusLabel.setFont(new Font(selectSansFont(), Font.PLAIN, 13));
        statusLabel.setForeground(ACCENT);

        JLabel subtitleLabel = new JLabel("Realtime room chat with private messages and history logging");
        subtitleLabel.setFont(new Font(selectSansFont(), Font.PLAIN, 12));
        subtitleLabel.setForeground(SUBTLE_TEXT);

        JPanel titleBlock = new JPanel(new BorderLayout(0, 4));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel, BorderLayout.NORTH);
        titleBlock.add(subtitleLabel, BorderLayout.CENTER);

        headerPanel.add(titleBlock, BorderLayout.CENTER);
        headerPanel.add(statusLabel, BorderLayout.EAST);

        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setBackground(PANEL_BACKGROUND);
        chatPane.setForeground(TEXT_COLOR);
        chatPane.setFont(new Font(selectMonoFont(), Font.PLAIN, 14));
        chatPane.setBorder(new EmptyBorder(14, 16, 14, 16));
        chatDocument = chatPane.getStyledDocument();

        JScrollPane scrollPane = new JScrollPane(chatPane);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        usersModel = new DefaultListModel<>();
        usersList = new JList<>(usersModel);
        usersList.setFont(new Font(selectSansFont(), Font.PLAIN, 13));
        usersList.setBackground(PANEL_BACKGROUND);
        usersList.setForeground(TEXT_COLOR);
        usersList.setBorder(new EmptyBorder(8, 8, 8, 8));
        usersList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 1) {
                    startDirectMessageToSelectedUser();
                }
            }
        });

        usersLabel = new JLabel("Users online (0)");
        usersLabel.setFont(new Font(selectSansFont(), Font.BOLD, 13));
        usersLabel.setForeground(TEXT_COLOR);

        JLabel usersHint = new JLabel("Click a user to prefill a private message");
        usersHint.setFont(new Font(selectSansFont(), Font.PLAIN, 11));
        usersHint.setForeground(SUBTLE_TEXT);

        JPanel usersHeader = new JPanel(new BorderLayout(0, 4));
        usersHeader.setOpaque(false);
        usersHeader.add(usersLabel, BorderLayout.NORTH);
        usersHeader.add(usersHint, BorderLayout.CENTER);

        JScrollPane usersScrollPane = new JScrollPane(usersList);
        usersScrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        usersScrollPane.setPreferredSize(new Dimension(190, 100));
        usersScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel usersPanel = new JPanel(new BorderLayout(0, 10));
        usersPanel.setBackground(BACKGROUND);
        usersPanel.add(usersHeader, BorderLayout.NORTH);
        usersPanel.add(usersScrollPane, BorderLayout.CENTER);

        inputField = new JTextField();
        inputField.setFont(new Font(selectSansFont(), Font.PLAIN, 14));
        inputField.setBorder(new EmptyBorder(10, 12, 10, 12));
        sendButton = new JButton("Send");
        sendButton.setFocusPainted(false);
        sendButton.setBackground(ACCENT);
        sendButton.setForeground(Color.WHITE);
        sendButton.setOpaque(true);
        sendButton.setBorderPainted(false);
        sendButton.setContentAreaFilled(true);
        sendButton.setFont(new Font(selectSansFont(), Font.BOLD, 13));
        sendButton.setPreferredSize(new Dimension(110, 42));

        hintLabel = new JLabel("Enter to send. Use /dm <username> <message> for private chat.");
        hintLabel.setFont(new Font(selectSansFont(), Font.PLAIN, 12));
        hintLabel.setForeground(SUBTLE_TEXT);

        JPanel composerPanel = new JPanel(new BorderLayout(10, 10));
        composerPanel.setBackground(PANEL_BACKGROUND);
        composerPanel.setBorder(new EmptyBorder(12, 16, 14, 16));
        composerPanel.add(inputField, BorderLayout.CENTER);
        composerPanel.add(sendButton, BorderLayout.EAST);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(PANEL_BACKGROUND);
        bottomPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));
        bottomPanel.add(hintLabel, BorderLayout.NORTH);
        bottomPanel.add(composerPanel, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 0));
        centerPanel.setBackground(BACKGROUND);
        centerPanel.setBorder(new EmptyBorder(0, 16, 0, 16));
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(usersPanel, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        setVisible(true);
        SwingUtilities.invokeLater(inputField::requestFocusInWindow);
    }

    public String promptForUsername(String prompt) {
        while (true) {
            String username = (String) JOptionPane.showInputDialog(
                this,
                prompt == null ? "Enter your username:" : prompt,
                "Connect to Chat",
                JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                null
            );

            if (username == null) {
                return null;
            }

            String trimmed = username.trim();
            if (!trimmed.isEmpty()) {
                return trimmed;
            }

            JOptionPane.showMessageDialog(
                this,
                "Username is required.",
                "Invalid Username",
                JOptionPane.WARNING_MESSAGE
            );
        }
    }

    public void setChatTitle(String username) {
        SwingUtilities.invokeLater(() -> {
            currentUsername = username;
            setTitle("Java Chat App - " + username);
            statusLabel.setText("Signed in as " + username);
        });
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            messageSender.send(text);
            inputField.setText("");
            inputField.requestFocusInWindow();
        }
    }

    public void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            appendStyledLine(message, colorForMessage(message));
            chatPane.setCaretPosition(chatDocument.getLength());
        });
    }

    public void showError(String message) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
            this,
            message,
            "Chat Client Error",
            JOptionPane.ERROR_MESSAGE
        ));
    }

    public void setInputEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            inputField.setEnabled(enabled);
            sendButton.setEnabled(enabled);
            statusLabel.setText(enabled ? statusLabel.getText() : "Disconnected");
            hintLabel.setText(enabled
                ? "Enter to send. Use /dm <username> <message> for private chat."
                : "This client is offline. Close the window or reconnect by restarting the client.");
        });
    }

    public void updateUsers(List<String> usernames) {
        SwingUtilities.invokeLater(() -> {
            String selectedUser = usersList.getSelectedValue();
            usersModel.clear();
            for (String username : usernames) {
                if (username != null && !username.isBlank()) {
                    usersModel.addElement(username);
                }
            }
            usersLabel.setText("Users online (" + usersModel.size() + ")");
            if (selectedUser != null && usersModel.contains(selectedUser)) {
                usersList.setSelectedValue(selectedUser, true);
            }
        });
    }

    private void startDirectMessageToSelectedUser() {
        String selectedUser = usersList.getSelectedValue();
        if (selectedUser == null || selectedUser.isBlank()) {
            return;
        }
        if (currentUsername != null && selectedUser.equalsIgnoreCase(currentUsername)) {
            return;
        }

        String existingText = inputField.getText().trim();
        String prefix = "/dm " + selectedUser + " ";
        if (!existingText.startsWith(prefix)) {
            inputField.setText(prefix);
        }
        inputField.requestFocusInWindow();
        inputField.setCaretPosition(inputField.getText().length());
        hintLabel.setText("Direct message to " + selectedUser + ". Press Enter or click Send.");
    }

    private void appendStyledLine(String message, Color color) {
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setForeground(attrs, color);
        StyleConstants.setFontFamily(attrs, selectMonoFont());
        StyleConstants.setFontSize(attrs, 14);

        try {
            chatDocument.insertString(chatDocument.getLength(), message + System.lineSeparator(), attrs);
        } catch (BadLocationException e) {
            throw new IllegalStateException("Unable to append chat message.", e);
        }
    }

    private Color colorForMessage(String message) {
        if (message.contains("[DM ")) {
            return DM_COLOR;
        }
        if (message.contains("[SERVER]")) {
            return SERVER_COLOR;
        }
        return TEXT_COLOR;
    }

    private static void applySystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fallback to default look and feel if the system one is unavailable.
        }
    }

    private static String selectSansFont() {
        return hasFont("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF;
    }

    private static String selectMonoFont() {
        if (hasFont("Cascadia Mono")) {
            return "Cascadia Mono";
        }
        if (hasFont("Consolas")) {
            return "Consolas";
        }
        return Font.MONOSPACED;
    }

    private static boolean hasFont(String fontName) {
        String[] availableFonts = GraphicsEnvironment
            .getLocalGraphicsEnvironment()
            .getAvailableFontFamilyNames();
        for (String availableFont : availableFonts) {
            if (availableFont.equalsIgnoreCase(fontName)) {
                return true;
            }
        }
        return false;
    }

    @FunctionalInterface
    public interface MessageSender {
        void send(String message);
    }
}
