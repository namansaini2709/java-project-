# Java Chat App

A multi-client chat application built with Java sockets and concurrency utilities.

## Current scope

The first implementation includes:

- A threaded chat server
- A console chat client
- Username prompt on connect
- Broadcast messaging to all connected clients
- Graceful disconnect handling
- A Swing GUI class scaffold for later integration

## Project structure

```text
src/
  server/
    ChatServer.java
    ClientHandler.java
  client/
    ChatClient.java
    ClientGUI.java
  util/
    AESUtil.java
    ChatLogger.java
```

## Compile

```bash
javac -d out src/server/*.java src/client/*.java src/util/*.java
```

## Run the server

```bash
java -cp out server.ChatServer
```

## Run a client

```bash
java -cp out client.ChatClient
```

You can also pass a host and port:

```bash
java -cp out client.ChatClient localhost 5000
```

## Notes

- Type `/quit` in a client to disconnect cleanly.
- `AESUtil` and `ChatLogger` are included for later feature upgrades but are not wired into the chat flow yet.
