package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import util.AESUtil;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private PrintWriter out;
    private String username = "Unknown";
    private boolean joined;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)
        ) {
            out = writer;
            out.println("Enter your username:");

            String requestedUsername = in.readLine();
            if (requestedUsername == null || requestedUsername.trim().isEmpty()) {
                out.println("Disconnected: username is required.");
                return;
            }

            username = requestedUsername.trim();
            ChatServer.addClientWriter(out);
            if (!ChatServer.registerUser(username, out)) {
                ChatServer.removeClientWriter(out);
                out.println("Disconnected: username already in use.");
                return;
            }

            joined = true;
            ChatServer.broadcastUserList();
            ChatServer.broadcast("[SERVER] " + username + " joined the chat.");
            ChatServer.sendToClient(
                out,
                "[SERVER] Commands: /dm <username> <message>, /quit"
            );

            String message;
            while ((message = in.readLine()) != null) {
                String decryptedMessage = decodeIncomingMessage(message);
                if (decryptedMessage == null) {
                    ChatServer.sendToClient(out, "[SERVER] Failed to decrypt incoming message.");
                    continue;
                }

                String trimmed = decryptedMessage.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                if ("/quit".equalsIgnoreCase(trimmed)) {
                    out.println("[SERVER] Disconnecting...");
                    break;
                }

                if (trimmed.startsWith("/dm ")) {
                    handleDirectMessage(trimmed);
                    continue;
                }

                ChatServer.broadcast("[" + username + "] " + trimmed);
            }
        } catch (IOException e) {
            System.out.println("Connection lost for " + username + ": " + e.getMessage());
        } finally {
            if (out != null) {
                ChatServer.removeClientWriter(out);
                if (joined) {
                    ChatServer.removeUser(username);
                    ChatServer.broadcastUserList();
                    ChatServer.broadcast("[SERVER] " + username + " left the chat.");
                }
            }

            try {
                socket.close();
            } catch (IOException ignored) {
                // Nothing useful to do on socket close failure during cleanup.
            }
        }
    }

    private void handleDirectMessage(String rawMessage) {
        String[] parts = rawMessage.split(" ", 3);
        if (parts.length < 3) {
            ChatServer.sendToClient(out, "[SERVER] Usage: /dm <username> <message>");
            return;
        }

        String targetUser = parts[1].trim();
        String dmContent = parts[2].trim();
        if (targetUser.isEmpty() || dmContent.isEmpty()) {
            ChatServer.sendToClient(out, "[SERVER] Usage: /dm <username> <message>");
            return;
        }

        PrintWriter targetWriter = ChatServer.findUserWriter(targetUser);
        if (targetWriter == null) {
            ChatServer.sendToClient(out, "[SERVER] User '" + targetUser + "' not found.");
            return;
        }

        if (targetWriter == out) {
            ChatServer.sendToClient(out, "[SERVER] You cannot DM yourself.");
            return;
        }

        ChatServer.sendToClient(targetWriter, "[DM from " + username + "] " + dmContent);
        ChatServer.sendToClient(out, "[DM to " + targetUser + "] " + dmContent);
    }

    private String decodeIncomingMessage(String rawMessage) {
        if (rawMessage == null) {
            return null;
        }
        if (!rawMessage.startsWith("DATA|")) {
            return rawMessage;
        }

        try {
            return AESUtil.decrypt(rawMessage.substring("DATA|".length()));
        } catch (Exception e) {
            return null;
        }
    }
}
