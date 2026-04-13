package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import util.AESUtil;

public class ChatClient {
    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;

        try (
            Socket socket = new Socket(host, port);
            BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true)
        ) {
            String prompt = readServerMessage(serverIn);
            ClientGUI gui = createGui(serverOut, socket);
            String username = gui.promptForUsername(prompt);
            if (username == null) {
                socket.close();
                gui.dispose();
                return;
            }

            serverOut.println(username);
            gui.setChatTitle(username);
            gui.appendMessage("Connected to chat server at " + host + ":" + port);
            gui.appendMessage("Type /quit to leave.");
            gui.appendMessage("Use /dm <username> <message> for a private message.");

            Thread readerThread = new Thread(() -> readMessages(serverIn, gui), "chat-client-reader");
            readerThread.setDaemon(true);
            readerThread.start();

            readerThread.join();
        } catch (IOException e) {
            showStartupError("Client error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            showStartupError("Client interrupted.");
        }
    }

    private static String readServerMessage(BufferedReader serverIn) throws IOException {
        return serverIn.readLine();
    }

    private static ClientGUI createGui(PrintWriter serverOut, Socket socket) {
        CountDownLatch latch = new CountDownLatch(1);
        final ClientGUI[] guiRef = new ClientGUI[1];

        SwingUtilities.invokeLater(() -> {
            ClientGUI gui = new ClientGUI(message -> sendEncrypted(serverOut, message));
            gui.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    sendEncrypted(serverOut, "/quit");
                    try {
                        socket.close();
                    } catch (IOException ignored) {
                        // Cleanup is best effort during window close.
                    } finally {
                        gui.dispose();
                    }
                }
            });
            guiRef[0] = gui;
            latch.countDown();
        });

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while creating chat window.", e);
        }

        return guiRef[0];
    }

    private static void readMessages(BufferedReader serverIn, ClientGUI gui) {
        try {
            String serverMessage;
            while ((serverMessage = readServerMessage(serverIn)) != null) {
                if (serverMessage.startsWith("USERS|")) {
                    gui.updateUsers(parseUsers(serverMessage));
                } else if (serverMessage.startsWith("MSG|")) {
                    gui.appendMessage(decryptPayload(serverMessage.substring("MSG|".length()), gui));
                } else {
                    gui.appendMessage(serverMessage);
                }
            }
            gui.appendMessage("[SERVER] Connection closed.");
        } catch (IOException e) {
            gui.appendMessage("[SERVER] Disconnected from server: " + e.getMessage());
        } finally {
            gui.setInputEnabled(false);
        }
    }

    private static void showStartupError(String message) {
        JOptionPane.showMessageDialog(
            null,
            message,
            "Chat Client Error",
            JOptionPane.ERROR_MESSAGE
        );
    }

    private static List<String> parseUsers(String message) {
        String payload = message.substring("USERS|".length()).trim();
        if (payload.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(payload.split(",")));
    }

    private static void sendEncrypted(PrintWriter serverOut, String message) {
        try {
            serverOut.println("DATA|" + AESUtil.encrypt(message));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt outgoing message.", e);
        }
    }

    private static String decryptPayload(String payload, ClientGUI gui) {
        try {
            return AESUtil.decrypt(payload);
        } catch (Exception e) {
            gui.showError("Failed to decrypt a server message.");
            return "[SERVER] Could not decrypt a message.";
        }
    }
}
