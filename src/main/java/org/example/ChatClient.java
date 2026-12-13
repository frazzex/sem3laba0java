package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;

public class ChatClient {
    private static final ConfigReader reader = ConfigReader.getInstance();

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

            String username;
            while (true) {
                System.out.print(prompt + " ");
                username = consoleReader.readLine();
                if (username == null) {
                    return;
                }
                username = username.trim();
                if (!username.isEmpty()) {
                    break;
                }
                System.out.println("Username cannot be empty. Try again.");
            }

            writer.println(username);

            Thread listenerThread = new Thread(() -> {
                try {
                    String serverMessage;
                    while ((serverMessage = serverReader.readLine()) != null) {
                        System.out.println(serverMessage);
                    }
                } catch (IOException ex) {
                    if (!socket.isClosed()) {
                        System.out.println("Connection lost: " + ex.getMessage());
                    }
                }
            });
            listenerThread.setDaemon(true);
            listenerThread.start();

            while (true) {
                System.out.println("\nChoose message type:");
                System.out.println("1 - Private message");
                System.out.println("2 - Broadcast message");
                System.out.println("exit - Disconnect");
                System.out.print("> ");

                String choice = consoleReader.readLine();
                if (choice == null) {
                    writer.println("exit");
                    break;
                }
                choice = choice.trim();

                if ("exit".equalsIgnoreCase(choice)) {
                    writer.println("exit");
                    break;
                }

                if ("1".equals(choice)) {
                    System.out.print("Enter private message text: ");
                    String text = consoleReader.readLine();
                    if (text == null) {
                        writer.println("exit");
                        break;
                    }
                    if (text.isBlank()) {
                        System.out.println("Message text cannot be empty.");
                        continue;
                    }
                    System.out.println("Private message mode selected (recipient selection will be added in step 4).");
                } else if ("2".equals(choice)) {
                    System.out.print("Enter broadcast message text: ");
                    String text = consoleReader.readLine();
                    if (text == null) {
                        writer.println("exit");
                        break;
                    }
                    if (text.isBlank()) {
                        System.out.println("Message text cannot be empty.");
                        continue;
                    }
                    writer.println("BROADCAST|" + text);
                } else {
                    System.out.println("Invalid choice. Enter 1, 2, or exit.");
                }
            }

        } catch (UnknownHostException ex) {
            System.out.println("Server not found: " + ex.getMessage());
        } catch (IOException ex) {
            System.out.println("I/O error: " + ex.getMessage());
        }
    }
}