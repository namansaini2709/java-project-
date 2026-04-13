# ☕ Java Chat Application — Complete Project Plan

> A full guide to building a production-quality client-server chat system in Java, covering architecture, implementation, upgrades, and security.

---

## 📋 Table of Contents

1. [Project Overview](#1-project-overview)
2. [Architecture](#2-architecture)
3. [Tech Stack](#3-tech-stack)
4. [Step-by-Step Build Plan](#4-step-by-step-build-plan)
   - [Step 1: Basic Server](#step-1-basic-server)
   - [Step 2: Basic Client](#step-2-basic-client)
   - [Step 3: Send & Receive Messages](#step-3-send--receive-messages)
   - [Step 4: Multi-Client Support](#step-4-multi-client-support-critical)
   - [Step 5: Broadcast Messages](#step-5-broadcast-messages)
5. [Critical Fixes & Improvements](#5-critical-fixes--improvements)
   - [Fix 1: Thread-Safe Client List](#fix-1-thread-safe-client-list)
   - [Fix 2: Use ExecutorService](#fix-2-use-executorservice-instead-of-raw-threads)
   - [Fix 3: Graceful Disconnect Handling](#fix-3-graceful-disconnect-handling)
   - [Fix 4: Persistent Read Loop](#fix-4-persistent-read-loop)
6. [Feature Roadmap](#6-feature-roadmap)
7. [GUI with Swing](#7-gui-with-swing)
8. [AES Encryption](#8-aes-encryption-security-edge)
9. [Project Structure](#9-project-structure)
10. [Evaluation Checklist](#10-evaluation-checklist)

---

## 1. Project Overview

You are building a **multi-client, real-time chat system** using Java's networking and concurrency libraries. The system consists of:

- A **Server** that manages connections, routes messages, and maintains state.
- One or more **Clients** that connect to the server, send messages, and display incoming messages in real time.

This project demonstrates core Computer Science concepts: **networking**, **multithreading**, **object-oriented design**, and optionally **cryptography**.

---

## 2. Architecture

```
                         ┌──────────────────────────────┐
                         │           SERVER              │
                         │                               │
                         │   ServerSocket (port 5000)    │
                         │          │                    │
                         │   ┌──────▼──────┐             │
                         │   │  Executor   │             │
                         │   │   Service   │             │
                         │   │  (Thread    │             │
                         │   │   Pool)     │             │
                         │   └──────┬──────┘             │
                         │          │ spawns             │
                         │  ┌───────▼──────────────────┐ │
                         │  │  ClientHandler (Thread)  │ │
                         │  │  ClientHandler (Thread)  │ │
                         │  │  ClientHandler (Thread)  │ │
                         │  └──────────────────────────┘ │
                         │                               │
                         │  CopyOnWriteArrayList<Writer> │
                         └──────────────────────────────┘
                               ▲         ▲         ▲
                        Socket │  Socket │  Socket │
                               │         │         │
                         ┌─────┴─┐  ┌────┴──┐  ┌──┴────┐
                         │Client1│  │Client2│  │Client3│
                         │  GUI  │  │  GUI  │  │  GUI  │
                         └───────┘  └───────┘  └───────┘
```

### Component Responsibilities

| Component | Responsibility |
|---|---|
| `ChatServer.java` | Opens port, accepts connections, hands off to thread pool |
| `ClientHandler.java` | Runs on its own thread, reads from one client, broadcasts to all |
| `ChatClient.java` | Connects to server, sends user input, receives messages |
| `ClientGUI.java` | Swing window with chat area, input field, send button |

---

## 3. Tech Stack

| Technology | Purpose |
|---|---|
| `ServerSocket` | Opens a port and listens for incoming client connections |
| `Socket` | Represents a live connection between server and one client |
| `BufferedReader` | Reads text data from a socket's input stream |
| `PrintWriter` | Writes text data to a socket's output stream |
| `ExecutorService` | Manages a thread pool — cleaner than raw `new Thread()` |
| `CopyOnWriteArrayList` | Thread-safe list to track all connected client writers |
| `Swing (JFrame etc.)` | Optional GUI for the chat window |

---

## 4. Step-by-Step Build Plan

### Step 1: Basic Server

Start a `ServerSocket` on port 5000 and block until a client connects.

```java
import java.net.*;
import java.io.*;

public class ChatServer {
    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(5000);
        System.out.println("Server started. Waiting for clients...");

        while (true) {
            Socket clientSocket = serverSocket.accept(); // blocks until a client connects
            System.out.println("Client connected: " + clientSocket.getInetAddress());
        }
    }
}
```

**Key point:** `server.accept()` is a **blocking call** — it halts execution until a client connects, then returns a `Socket` object representing that connection.

---

### Step 2: Basic Client

Connect to the server using its IP address and port number.

```java
import java.net.*;
import java.io.*;

public class ChatClient {
    public static void main(String[] args) throws IOException {
        Socket socket = new Socket("localhost", 5000); // use server IP in production
        System.out.println("Connected to server!");

        // Keep the connection alive for now
        Thread.sleep(5000);
        socket.close();
    }
}
```

**Key point:** Use `"localhost"` when running server and client on the same machine. Replace with the server machine's IP address for a real network.

---

### Step 3: Send & Receive Messages

Attach readers and writers to the socket's I/O streams.

```java
// On the SERVER side (inside ClientHandler)
BufferedReader in = new BufferedReader(
    new InputStreamReader(clientSocket.getInputStream())
);
PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
// The 'true' enables auto-flush — critical for real-time messaging

// On the CLIENT side
BufferedReader in = new BufferedReader(
    new InputStreamReader(socket.getInputStream())
);
PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

// Reading a message
String message = in.readLine(); // blocks until a full line is received

// Sending a message
out.println("Hello from client!");
```

**Key point:** `readLine()` blocks until a newline (`\n`) is received. `println()` automatically appends a newline, making them a natural pair.

---

### Step 4: Multi-Client Support (CRITICAL)

Without threading, the server can only talk to one client at a time. Each connected client must get its own dedicated thread.

```java
import java.util.concurrent.*;

public class ChatServer {
    private static final int PORT = 5000;
    private static ExecutorService threadPool = Executors.newCachedThreadPool();

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Server started on port " + PORT);

        while (true) {
            Socket clientSocket = serverSocket.accept();
            System.out.println("New client: " + clientSocket.getInetAddress());

            // Hand off to thread pool — server immediately goes back to accept()
            threadPool.execute(new ClientHandler(clientSocket));
        }
    }
}
```

**Why `ExecutorService` over `new Thread()`?**

| `new Thread()` | `ExecutorService` |
|---|---|
| Creates unlimited threads | Reuses threads from a pool |
| Can crash with too many clients | Handles load gracefully |
| No lifecycle management | Can be shut down cleanly |
| Beginner pattern | Industry-standard pattern |

---

### Step 5: Broadcast Messages

Maintain a shared list of all connected client writers. When any client sends a message, loop through the list and send to everyone.

```java
import java.util.*;
import java.util.concurrent.*;

public class ChatServer {
    // Thread-safe list — explained in Section 5
    static List<PrintWriter> clientWriters = new CopyOnWriteArrayList<>();

    public static void broadcast(String message) {
        for (PrintWriter writer : clientWriters) {
            writer.println(message);
        }
    }
}
```

**Flow:**
1. Client A types "Hello"
2. `ClientHandler` for Client A reads the message
3. `ClientHandler` calls `ChatServer.broadcast("Hello")`
4. `broadcast()` loops through all writers and sends to A, B, C, D...

---

## 5. Critical Fixes & Improvements

These are the upgrades that separate a basic prototype from a solid project.

---

### Fix 1: Thread-Safe Client List

**The problem:** `ArrayList` is NOT thread-safe. When two clients connect simultaneously, both their `ClientHandler` threads call `clients.add()` at the same time — this causes a `ConcurrentModificationException` and can corrupt the list.

```java
// ❌ WRONG — will crash under concurrent access
List<PrintWriter> clients = new ArrayList<>();

// ✅ CORRECT — designed for concurrent reads and writes
import java.util.concurrent.CopyOnWriteArrayList;
List<PrintWriter> clients = new CopyOnWriteArrayList<>();
```

**How `CopyOnWriteArrayList` works:** Every write operation (add/remove) creates a fresh copy of the underlying array. This means reads (broadcasts) are always safe and never blocked. Slightly slower for writes — but you're adding/removing clients rarely, while broadcasting happens constantly. Perfect fit.

---

### Fix 2: Use ExecutorService Instead of Raw Threads

```java
// ❌ Avoid — creates a new OS thread for every single client
new Thread(new ClientHandler(socket)).start();

// ✅ Better — reuses threads from a managed pool
ExecutorService pool = Executors.newCachedThreadPool();
pool.execute(new ClientHandler(socket));

// ✅ Even better — bounded pool for safety (max 100 threads)
ExecutorService pool = Executors.newFixedThreadPool(100);
pool.execute(new ClientHandler(socket));
```

Use `newCachedThreadPool()` during development, switch to `newFixedThreadPool(N)` for production to prevent resource exhaustion.

---

### Fix 3: Graceful Disconnect Handling

**The problem:** If a client closes the window or loses network, `readLine()` returns `null` and the loop crashes with a `NullPointerException` or `SocketException`. This exception propagates and can bring down the whole server.

```java
public class ClientHandler implements Runnable {
    private Socket socket;
    private PrintWriter out;
    private String username;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );
            out = new PrintWriter(socket.getOutputStream(), true);

            // Get username on connect
            out.println("Enter your username:");
            username = in.readLine();
            ChatServer.clientWriters.add(out);
            ChatServer.broadcast("🟢 " + username + " has joined the chat.");

            String message;
            while ((message = in.readLine()) != null) {  // null = client disconnected
                if (message.startsWith("/dm ")) {
                    handleDirectMessage(message);
                } else {
                    ChatServer.broadcast("[" + username + "]: " + message);
                }
            }

        } catch (IOException e) {
            System.out.println("Connection lost: " + username);
        } finally {
            // ALWAYS clean up, even if an exception occurred
            if (out != null) ChatServer.clientWriters.remove(out);
            ChatServer.broadcast("🔴 " + username + " has left the chat.");
            try { socket.close(); } catch (IOException ignored) {}
        }
    }
}
```

**Key pattern:** The `finally` block guarantees the client is removed from the list regardless of whether they disconnected cleanly, crashed, or lost internet.

---

### Fix 4: Persistent Read Loop

**The problem:** If you only call `in.readLine()` once, you read exactly one message and then the thread ends. You need an infinite loop.

```java
// ❌ WRONG — reads only one message then stops
String message = in.readLine();
ChatServer.broadcast(message);

// ✅ CORRECT — keeps reading until client disconnects
String message;
while ((message = in.readLine()) != null) {
    ChatServer.broadcast("[" + username + "]: " + message);
}
```

The `while` condition does two things at once: reads a line AND checks if it's `null`. When `null`, it exits the loop cleanly.

---

## 6. Feature Roadmap

Build features in this order. Each tier builds on the last.

### 🟢 Tier 1 — Core (Must Have)

| Feature | Implementation Hint |
|---|---|
| Username system | Ask for username in `ClientHandler.run()` before entering the message loop |
| Join/leave notifications | Broadcast `"🟢 X joined"` after username set, `"🔴 X left"` in `finally` block |
| Graceful disconnect | Use `finally` block + remove writer from list (see Fix 3 above) |

---

### 🟡 Tier 2 — Intermediate (Should Have)

**Message Timestamps**

```java
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public static String withTimestamp(String message) {
    String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    return "[" + time + "] " + message;
}

// Usage in broadcast
ChatServer.broadcast(withTimestamp("[" + username + "]: " + message));
```

**Private Messaging (DMs)**

```java
// Client sends: /dm Alice Hello there!
// Server parses and routes only to Alice's writer

private void handleDirectMessage(String rawMessage) {
    // Format: /dm <username> <message>
    String[] parts = rawMessage.split(" ", 3);
    if (parts.length < 3) {
        out.println("Usage: /dm <username> <message>");
        return;
    }
    String targetUser = parts[1];
    String dmContent = parts[2];

    // Find target user's writer
    for (Map.Entry<String, PrintWriter> entry : ChatServer.userWriters.entrySet()) {
        if (entry.getKey().equalsIgnoreCase(targetUser)) {
            entry.getValue().println("[DM from " + username + "]: " + dmContent);
            out.println("[DM to " + targetUser + "]: " + dmContent); // echo back
            return;
        }
    }
    out.println("User '" + targetUser + "' not found.");
}
```

> Note: For DMs you'll need `Map<String, PrintWriter> userWriters = new ConcurrentHashMap<>()` on the server instead of (or in addition to) the plain list.

**Chat History Saving**

```java
import java.io.*;

public class ChatLogger {
    private static final String LOG_FILE = "chat_history.txt";

    public static synchronized void log(String message) {
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write(message);
            bw.newLine();
        } catch (IOException e) {
            System.err.println("Failed to write log: " + e.getMessage());
        }
    }
}

// Call in broadcast:
ChatLogger.log(withTimestamp("[" + username + "]: " + message));
```

---

### 🔴 Tier 3 — Advanced (Nice to Have)

| Feature | Notes |
|---|---|
| AES Encryption | See Section 8 below |
| Password login | Store username:hashedPassword in a file; use `MessageDigest` for SHA-256 hashing |
| File sharing | Encode file as Base64 string, send as a special message type, decode on client side |
| ~~Voice messages~~ | Skip — far outside scope, requires audio I/O, codecs, real-time streaming |

---

## 7. GUI with Swing

A GUI makes a huge difference in presentation. Here's a clean Swing layout:

```java
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class ClientGUI extends JFrame {
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;
    private PrintWriter out;

    public ClientGUI(PrintWriter out) {
        this.out = out;
        setTitle("Java Chat App");
        setSize(500, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Chat display area (read-only, scrollable)
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        chatArea.setLineWrap(true);
        JScrollPane scrollPane = new JScrollPane(chatArea);
        add(scrollPane, BorderLayout.CENTER);

        // Bottom panel: input field + send button
        JPanel bottomPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        sendButton = new JButton("Send");

        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // Send on button click
        sendButton.addActionListener(e -> sendMessage());

        // Send on Enter key
        inputField.addActionListener(e -> sendMessage());

        setVisible(true);
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            out.println(text);
            inputField.setText("");
        }
    }

    // Called from the receive thread to update UI safely
    public void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(message + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength()); // auto-scroll
        });
    }
}
```

**Critical Swing rule:** Never update the GUI from a background thread. Always use `SwingUtilities.invokeLater()` when appending messages received on the network thread.

---

## 8. AES Encryption (Security Edge)

Encrypting messages adds significant marks in evaluation. Here's a clean, working implementation.

### Concept

- Both server and client share a **secret key** (hardcoded for demo purposes).
- The client encrypts every message before sending.
- The server decrypts after receiving.
- The server re-encrypts before broadcasting.
- Each client decrypts on display.

### Implementation

```java
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.Base64;

public class AESUtil {
    private static final String SECRET_KEY = "MySecretKey12345"; // Must be exactly 16 chars
    private static final String ALGORITHM = "AES";

    public static String encrypt(String plainText) throws Exception {
        SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(), ALGORITHM);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        byte[] encrypted = cipher.doFinal(plainText.getBytes());
        return Base64.getEncoder().encodeToString(encrypted); // encode to string for transmission
    }

    public static String decrypt(String encryptedText) throws Exception {
        SecretKeySpec keySpec = new SecretKeySpec(SECRET_KEY.getBytes(), ALGORITHM);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] decoded = Base64.getDecoder().decode(encryptedText);
        return new String(cipher.doFinal(decoded));
    }
}
```

### Usage in ClientHandler

```java
// In ClientHandler — decrypt incoming, broadcast encrypted
String encryptedMessage = in.readLine();
String plainText = AESUtil.decrypt(encryptedMessage);

// Re-encrypt for broadcast
String toSend = AESUtil.encrypt("[" + username + "]: " + plainText);
ChatServer.broadcast(toSend);
```

### Usage in Client

```java
// Before sending
out.println(AESUtil.encrypt(userInput));

// After receiving
String plain = AESUtil.decrypt(in.readLine());
gui.appendMessage(plain);
```

**In your presentation:** Mention that in production, the shared key would be exchanged using asymmetric cryptography (RSA key exchange), not hardcoded. This shows awareness of the full picture.

---

## 9. Project Structure

```
JavaChatApp/
│
├── src/
│   ├── server/
│   │   ├── ChatServer.java         # Main server — opens port, manages thread pool
│   │   └── ClientHandler.java      # Runnable — handles one client's I/O
│   │
│   ├── client/
│   │   ├── ChatClient.java         # Main client — connects, starts GUI and reader
│   │   └── ClientGUI.java          # Swing window
│   │
│   └── util/
│       ├── AESUtil.java            # Encryption/decryption helper
│       └── ChatLogger.java         # Writes messages to chat_history.txt
│
├── chat_history.txt                # Auto-generated at runtime
└── README.md                       # How to run the project
```

---

## 10. Evaluation Checklist

Use this before submission.

### Functionality
- [ ] Server starts and listens on port 5000
- [ ] Multiple clients can connect simultaneously
- [ ] Messages are broadcast to all clients in real time
- [ ] Username is requested on connect
- [ ] Join and leave notifications are shown
- [ ] Graceful disconnect (no server crash when client leaves)

### Code Quality
- [ ] `CopyOnWriteArrayList` used (not `ArrayList`)
- [ ] `ExecutorService` used (not raw `new Thread()`)
- [ ] `finally` block handles disconnect cleanup
- [ ] Read loop uses `while((msg = in.readLine()) != null)`
- [ ] GUI updates use `SwingUtilities.invokeLater()`

### Bonus / Extra Marks
- [ ] Message timestamps shown
- [ ] Private messaging (`/dm` command) works
- [ ] Chat history saved to file
- [ ] AES encryption implemented and demonstrated
- [ ] GUI is clean and usable

---

## 📝 Quick Run Instructions

```bash
# 1. Compile everything
javac -d out src/server/*.java src/client/*.java src/util/*.java

# 2. Start the server (in one terminal)
java -cp out server.ChatServer

# 3. Start clients (in separate terminals — as many as you want)
java -cp out client.ChatClient
java -cp out client.ChatClient
java -cp out client.ChatClient
```

---

*Built for a college Java networking project. Architecture follows standard client-server patterns used in production systems.*
