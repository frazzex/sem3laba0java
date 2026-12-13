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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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

    static void registerClient(ClientHandler handler) {
        clientHandlers.add(handler);
    }

    static void removeClient(ClientHandler handler) {
        clientHandlers.remove(handler);
    }

    static void broadcast(String message, ClientHandler excludeUser) {
        for (ClientHandler handler : clientHandlers) {
            if (handler != excludeUser) {
                handler.sendMessage(message);
            }
        }
    }

    static void sendMessageToUser(String message, String username) {
        for (ClientHandler handler : clientHandlers) {
            if (username != null && username.equals(handler.getUsername())) {
                handler.sendMessage(message);
                return;
            }
        }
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

            logger.info("Client '{}' registered from {}", username, socket.getRemoteSocketAddress());

            String text;
            while ((text = reader.readLine()) != null) {
                if (text.equalsIgnoreCase("exit")) {
                    logger.info("Client '{}' requested disconnect", username);
                    break;
                }
                logger.info("Received raw line from '{}': {}", username, text);
            }
        } catch (IOException ex) {
            logger.error("Error handling client '{}': {}", username, ex.getMessage(), ex);
        } finally {
            ChatServer.removeClient(this);
            closeQuietly();
            logger.info("Client '{}' disconnected. Active clients: {}", username, ChatServer.clientHandlers.size());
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