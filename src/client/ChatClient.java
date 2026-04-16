package client;

import java.io.*;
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
import util.FileTransferManager;

public class ChatClient {
    private static Socket fileSocket;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5000;
        int filePort = 5001;

        try (
            Socket socket = new Socket(host, port);
            BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true)
        ) {
            fileSocket = new Socket(host, filePort);
            String prompt = readServerMessage(serverIn);
            ClientGUI gui = createGui(serverOut, socket, fileSocket);
            String username = gui.promptForUsername(prompt);
            if (username == null) {
                socket.close();
                fileSocket.close();
                gui.dispose();
                return;
            }

            serverOut.println(username);
            gui.setChatTitle(username);
            gui.appendMessage("Connected to chat server at " + host + ":" + port);
            gui.appendMessage("File transfer ready on port " + filePort);

            Thread readerThread = new Thread(() -> readMessages(serverIn, gui), "chat-client-reader");
            readerThread.setDaemon(true);
            readerThread.start();

            Thread fileReaderThread = new Thread(() -> readFileTransfers(fileSocket, gui), "file-client-reader");
            fileReaderThread.setDaemon(true);
            fileReaderThread.start();

            readerThread.join();
        } catch (IOException e) {
            showStartupError("Client error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            showStartupError("Client interrupted.");
        }
    }

    private static ClientGUI createGui(PrintWriter serverOut, Socket socket, Socket fileSocket) {
        CountDownLatch latch = new CountDownLatch(1);
        final ClientGUI[] guiRef = new ClientGUI[1];

        SwingUtilities.invokeLater(() -> {
            ClientGUI gui = new ClientGUI(new ClientGUI.MessageSender() {
                @Override
                public void send(String message) {
                    sendEncrypted(serverOut, message);
                }

                @Override
                public void sendFile(File file) {
                    new Thread(() -> {
                        try {
                            if (guiRef[0] != null) guiRef[0].appendMessage("[SYSTEM] Sending file: " + file.getName());
                            FileTransferManager.sendFile(fileSocket, file);
                            if (guiRef[0] != null) guiRef[0].appendMessage("[SYSTEM] File sent successfully.");
                        } catch (IOException e) {
                            if (guiRef[0] != null) guiRef[0].showError("Failed to send file: " + e.getMessage());
                        }
                    }).start();
                }
            });

            gui.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    sendEncrypted(serverOut, "/quit");
                    try {
                        socket.close();
                        fileSocket.close();
                    } catch (IOException ignored) {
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

    private static void readFileTransfers(Socket fileSocket, ClientGUI gui) {
        try {
            DataInputStream dis = new DataInputStream(fileSocket.getInputStream());
            while (!fileSocket.isClosed()) {
                String fileName = dis.readUTF();
                long fileSize = dis.readLong();

                if (gui.promptFileDownload(fileName, fileSize)) {
                    File downloadDir = new File("downloads");
                    if (!downloadDir.exists()) downloadDir.mkdir();

                    File destFile = new File(downloadDir, fileName);
                    try (FileOutputStream fos = new FileOutputStream(destFile)) {
                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        long totalRead = 0;
                        while (totalRead < fileSize && (bytesRead = dis.read(buffer, 0, (int) Math.min(buffer.length, fileSize - totalRead))) != -1) {
                            fos.write(buffer, 0, bytesRead);
                            totalRead += bytesRead;
                        }
                        gui.appendMessage("[SYSTEM] File received: " + fileName + " (Saved to downloads/)");
                    }
                } else {
                    // Skip the file data if user declines
                    dis.skipBytes((int) fileSize);
                    gui.appendMessage("[SYSTEM] File transfer declined: " + fileName);
                }
            }
        } catch (IOException e) {
            if (!fileSocket.isClosed()) {
                gui.appendMessage("[SYSTEM] File transfer connection lost.");
            }
        }
    }

    private static String readServerMessage(BufferedReader serverIn) throws IOException {
        return serverIn.readLine();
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
