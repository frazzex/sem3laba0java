package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

public class ChatClient {
    private static final ConfigReader reader = ConfigReader.getInstance();
    private static final Object usersLock = new Object();
    private static List<String> latestUsers = new ArrayList<>();
    private static boolean usersUpdated = false;

    public static void main(String[] args) {
        String host = reader.getHost();
        int port = reader.getPort();

        try (Socket socket = new Socket(host, port);
             BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader serverReader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            System.out.println("Connected to the chat server (" + host + ":" + port + ")");

            String prompt = serverReader.readLine();
            if (prompt == null) {
                System.out.println("Server closed connection before sending prompt.");
                return;
            }

            System.out.print(prompt + " ");
            String username = consoleReader.readLine();
            if (username == null || username.isBlank()) {
                System.out.println("Username cannot be empty.");
                return;
            }
            username = username.trim();
            writer.println(username);

            Thread listenerThread = new Thread(() -> {
                try {
                    String serverMessage;
                    while ((serverMessage = serverReader.readLine()) != null) {
                        if (serverMessage.startsWith("USERS|")) {
                            String rawList = serverMessage.substring("USERS|".length());
                            List<String> parsed = new ArrayList<>();
                            if (!rawList.isBlank()) {
                                for (String user : rawList.split(",")) {
                                    String trimmed = user.trim();
                                    if (!trimmed.isEmpty()) {
                                        parsed.add(trimmed);
                                    }
                                }
                            }
                            synchronized (usersLock) {
                                latestUsers = parsed;
                                usersUpdated = true;
                                usersLock.notifyAll();
                            }
                        } else {
                            System.out.println(serverMessage);
                        }
                    }
                } catch (IOException ex) {
                    if (!socket.isClosed()) {
                        System.out.println("Connection lost: " + ex.getMessage());
                    }
                } finally {
                    synchronized (usersLock) {
                        usersUpdated = true;
                        usersLock.notifyAll();
                    }
                }
            });
            listenerThread.setDaemon(true);
            listenerThread.start();

            while (true) {
                System.out.println("\n1 - Send private message");
                System.out.println("2 - Send broadcast message");
                System.out.println("exit - Quit");
                System.out.print("> ");

                String choice = consoleReader.readLine();
                if (choice == null || "exit".equalsIgnoreCase(choice.trim())) {
                    writer.println("exit");
                    break;
                }

                String trimmedChoice = choice.trim();
                if ("1".equals(trimmedChoice)) {
                    List<String> users = requestUsersList(writer);
                    if (users.isEmpty()) {
                        System.out.println("No other connected users.");
                        continue;
                    }

                    System.out.println("Connected users:");
                    for (int i = 0; i < users.size(); i++) {
                        System.out.println((i + 1) + ". " + users.get(i));
                    }

                    String recipient = chooseRecipient(consoleReader, users);
                    if (recipient == null) {
                        continue;
                    }

                    System.out.print("Message text: ");
                    String text = consoleReader.readLine();
                    if (text == null || text.isBlank()) {
                        System.out.println("Message text cannot be empty.");
                        continue;
                    }

                    writer.println("PRIVATE|" + recipient + "|" + text);
                } else if ("2".equals(trimmedChoice)) {
                    System.out.print("Broadcast message text: ");
                    String text = consoleReader.readLine();
                    if (text == null || text.isBlank()) {
                        System.out.println("Message text cannot be empty.");
                        continue;
                    }

                    writer.println("BROADCAST|" + text);
                } else {
                    System.out.println("Invalid choice.");
                }
            }

        } catch (UnknownHostException ex) {
            System.out.println("Server not found: " + ex.getMessage());
        } catch (IOException ex) {
            System.out.println("I/O error: " + ex.getMessage());
        }
    }

    private static List<String> requestUsersList(PrintWriter writer) {
        synchronized (usersLock) {
            usersUpdated = false;
            writer.println("GET_USERS");
            long deadline = System.currentTimeMillis() + 3000;
            while (!usersUpdated && System.currentTimeMillis() < deadline) {
                long remaining = deadline - System.currentTimeMillis();
                try {
                    usersLock.wait(remaining);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            return new ArrayList<>(latestUsers);
        }
    }

    private static String chooseRecipient(BufferedReader consoleReader, List<String> users) throws IOException {
        System.out.print("Select recipient by number or username: ");
        String input = consoleReader.readLine();
        if (input == null || input.isBlank()) {
            return null;
        }
        String trimmed = input.trim();

        try {
            int index = Integer.parseInt(trimmed);
            if (index >= 1 && index <= users.size()) {
                return users.get(index - 1);
            }
            System.out.println("Invalid number.");
            return null;
        } catch (NumberFormatException ignored) {
            for (String user : users) {
                if (user.equalsIgnoreCase(trimmed)) {
                    return user;
                }
            }
            System.out.println("User not found.");
            return null;
        }
    }
}