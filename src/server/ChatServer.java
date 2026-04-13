package server;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import util.AESUtil;
import util.ChatLogger;

public class ChatServer {
    public static final int PORT = 5000;
    private static final int MAX_CLIENTS = 100;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final List<PrintWriter> CLIENT_WRITERS = new CopyOnWriteArrayList<>();
    private static final Map<String, ClientConnection> USER_CONNECTIONS = new ConcurrentHashMap<>();
    private static final ExecutorService THREAD_POOL = Executors.newFixedThreadPool(MAX_CLIENTS);

    public static void main(String[] args) {
        System.out.println("Chat server starting on port " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server started. Waiting for clients...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected: " + clientSocket.getRemoteSocketAddress());
                THREAD_POOL.execute(new ClientHandler(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            THREAD_POOL.shutdown();
        }
    }

    public static void addClientWriter(PrintWriter writer) {
        CLIENT_WRITERS.add(writer);
    }

    public static void removeClientWriter(PrintWriter writer) {
        CLIENT_WRITERS.remove(writer);
    }

    public static boolean registerUser(String username, PrintWriter writer) {
        return USER_CONNECTIONS.putIfAbsent(username.toLowerCase(), new ClientConnection(username, writer)) == null;
    }

    public static void removeUser(String username) {
        if (username != null) {
            USER_CONNECTIONS.remove(username.toLowerCase());
        }
    }

    public static PrintWriter findUserWriter(String username) {
        if (username == null) {
            return null;
        }
        ClientConnection connection = USER_CONNECTIONS.get(username.toLowerCase());
        return connection == null ? null : connection.writer();
    }

    public static void broadcast(String message) {
        String formatted = withTimestamp(message);
        for (PrintWriter writer : CLIENT_WRITERS) {
            writer.println(encryptPayload(formatted));
        }
        ChatLogger.log(formatted);
        System.out.println(formatted);
    }

    public static void sendToClient(PrintWriter writer, String message) {
        if (writer == null) {
            return;
        }
        String formatted = withTimestamp(message);
        writer.println(encryptPayload(formatted));
        ChatLogger.log(formatted);
        System.out.println(formatted);
    }

    public static void broadcastUserList() {
        List<String> usernames = new ArrayList<>();
        for (ClientConnection connection : USER_CONNECTIONS.values()) {
            usernames.add(connection.username());
        }
        usernames.sort(String.CASE_INSENSITIVE_ORDER);
        String payload = "USERS|" + String.join(",", usernames);
        for (PrintWriter writer : CLIENT_WRITERS) {
            writer.println(payload);
        }
    }

    private static String withTimestamp(String message) {
        return "[" + LocalTime.now().format(TIME_FORMAT) + "] " + message;
    }

    private static String encryptPayload(String message) {
        try {
            return "MSG|" + AESUtil.encrypt(message);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt chat payload.", e);
        }
    }

    private record ClientConnection(String username, PrintWriter writer) {
    }
}
