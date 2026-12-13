package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class ChatServer {
    private static final ConfigReader configReader = ConfigReader.getInstance();

    static final Set<ClientHandler> clientHandlers = ConcurrentHashMap.newKeySet();

    private static final Logger logger = LoggerFactory.getLogger(ChatServer.class);

    public static void main(String[] args) {
        int port = configReader.getPort();
        logger.info("Starting chat server on port {}", port);

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            logger.info("Waiting for clients...");
            while (true) {
                Socket socket = serverSocket.accept();
                logger.info("Client connected from {}", socket.getRemoteSocketAddress());
                ClientHandler clientHandler = new ClientHandler(socket);
                clientHandlers.add(clientHandler);
                clientHandler.start();
            }
        } catch (IOException ex) {
            logger.error("Server error on port {}: {}", port, ex.getMessage(), ex);
        }
    }

    static void removeClient(ClientHandler handler) {
        clientHandlers.remove(handler);
    }

    static List<String> getConnectedUsernames(ClientHandler excludeUser) {
        return clientHandlers.stream()
                .filter(handler -> handler != excludeUser && handler.getUsername() != null)
                .map(ClientHandler::getUsername)
                .collect(Collectors.toList());
    }

    static void broadcast(String message) {
        for (ClientHandler handler : clientHandlers) {
            if (handler.getUsername() != null) {
                handler.sendMessage(message);
            }
        }
    }

    static boolean sendMessageToUser(String message, String targetUsername) {
        for (ClientHandler handler : clientHandlers) {
            if (targetUsername != null && targetUsername.equals(handler.getUsername())) {
                handler.sendMessage(message);
                return true;
            }
        }
        return false;
    }

    static String formatPrivateMessage(String sender, String recipient, String text) {
        return "[" + sender + " -> " + recipient + "]: " + text;
    }

    static String formatBroadcastMessage(String sender, String text) {
        return "[" + sender + " -> ALL]: " + text;
    }
}

class ClientHandler extends Thread {
    private final Socket socket;
    private PrintWriter writer;
    private String username;

    private static final Logger logger = LoggerFactory.getLogger(ClientHandler.class);

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try (InputStream input = socket.getInputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(input));
             OutputStream output = socket.getOutputStream();
             PrintWriter out = new PrintWriter(output, true)) {

            this.writer = out;
            out.println("Enter your username:");
            this.username = reader.readLine();

            if (username == null || username.isBlank()) {
                logger.warn("Client from {} disconnected without providing a username", socket.getRemoteSocketAddress());
                return;
            }

            this.username = username.trim();
            logger.info("Client '{}' registered from {}", username, socket.getRemoteSocketAddress());

            String text;
            while ((text = reader.readLine()) != null) {
                if ("exit".equalsIgnoreCase(text.trim())) {
                    logger.info("Client '{}' requested disconnect", username);
                    break;
                }

                if ("GET_USERS".equals(text)) {
                    List<String> users = ChatServer.getConnectedUsernames(this);
                    sendMessage("USERS|" + String.join(",", users));
                    continue;
                }

                if (text.startsWith("PRIVATE|")) {
                    handlePrivateMessage(text);
                    continue;
                }

                if (text.startsWith("BROADCAST|")) {
                    handleBroadcastMessage(text);
                    continue;
                }

                logger.warn("Unknown command from '{}': {}", username, text);
                sendMessage("Unknown command.");
            }
        } catch (IOException ex) {
            logger.error("Error handling client '{}': {}", username, ex.getMessage(), ex);
        } finally {
            ChatServer.removeClient(this);
            closeQuietly();
            logger.info("Client '{}' disconnected. Active clients: {}", username, ChatServer.clientHandlers.size());
        }
    }

    private void logIncomingMessage(String sender, String recipient, String text) {
        logger.info("Incoming message | sender: {} | recipient: {} | text: {}", sender, recipient, text);
    }

    private void handleBroadcastMessage(String rawMessage) {
        String payload = rawMessage.substring("BROADCAST|".length());
        if (payload.isBlank()) {
            logger.warn("Empty broadcast message from '{}'", username);
            sendMessage("Broadcast message text must not be empty.");
            return;
        }

        logIncomingMessage(username, "ALL", payload);
        String formatted = ChatServer.formatBroadcastMessage(username, payload);
        ChatServer.broadcast(formatted);
    }

    private void handlePrivateMessage(String rawMessage) {
        String withoutPrefix = rawMessage.substring("PRIVATE|".length());
        int separatorIndex = withoutPrefix.indexOf('|');
        if (separatorIndex <= 0) {
            logger.warn("Invalid private message format from '{}': {}", username, rawMessage);
            sendMessage("Invalid private message format.");
            return;
        }

        String recipient = withoutPrefix.substring(0, separatorIndex).trim();
        String payload = withoutPrefix.substring(separatorIndex + 1);

        if (recipient.isEmpty() || payload.isBlank()) {
            logger.warn("Empty recipient or message text from '{}'", username);
            sendMessage("Recipient and message text must not be empty.");
            return;
        }

        logIncomingMessage(username, recipient, payload);
        String formatted = ChatServer.formatPrivateMessage(username, recipient, payload);

        boolean sent = ChatServer.sendMessageToUser(formatted, recipient);
        if (!sent) {
            logger.warn("Recipient '{}' not found for private message from '{}'", recipient, username);
            sendMessage("User '" + recipient + "' is not connected.");
            return;
        }

        if (!recipient.equals(username)) {
            sendMessage(formatted);
        }
    }

    private void closeQuietly() {
        try {
            if (!socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ex) {
            logger.warn("Failed to close socket for client '{}': {}", username, ex.getMessage());
        }
    }

    void sendMessage(String message) {
        if (writer != null) {
            writer.println(message);
        }
    }

    String getUsername() {
        return username;
    }
}