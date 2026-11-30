package org.example.clientsevermsgexample;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Chat window for "User 2". It is the server: it listens on localhost and
 * talks to User 1 once User 1 connects. A background thread reads incoming
 * messages so the window never freezes, and the Send button / Enter key
 * writes messages out straight away, so both sides chat in real time.
 */
public class ServerView implements Initializable {

    public static final int CHAT_PORT = 6000;

    @FXML
    private AnchorPane ap_main;
    @FXML
    private Button button_send;
    @FXML
    private TextField tf_message;
    @FXML
    private ScrollPane sp_main;
    @FXML
    private VBox vbox_messages;

    private ServerSocket serverSocket;
    // Every connected User 1 window. Each one gets its own reader thread,
    // and User 2's messages go to all of them.
    private final List<Socket> clients = new CopyOnWriteArrayList<>();
    private final Map<Socket, DataOutputStream> outputs = new ConcurrentHashMap<>();
    private volatile boolean running = true;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ChatBubble.autoScroll(sp_main, vbox_messages);
        button_send.setOnAction(e -> sendMessage());
        tf_message.setOnAction(e -> sendMessage()); // Enter key sends too

        Thread serverThread = new Thread(this::runServer, "chat-server");
        serverThread.setDaemon(true);
        serverThread.start();
    }

    private void runServer() {
        try {
            // Bind to the loopback address only: localhost chat, nothing from outside.
            serverSocket = new ServerSocket(CHAT_PORT, 50, InetAddress.getLoopbackAddress());
            status("Server started on localhost:" + CHAT_PORT + ". Waiting for User 1...");

            // Keep accepting, so User 1 can leave and come back (or open more windows).
            while (running) {
                Socket client = serverSocket.accept();
                clients.add(client);
                outputs.put(client, new DataOutputStream(client.getOutputStream()));
                status("User 1 connected!");

                Thread reader = new Thread(() -> readFrom(client), "chat-server-reader");
                reader.setDaemon(true);
                reader.start();
            }
        } catch (IOException e) {
            if (running) status("Server error: " + e.getMessage()
                    + " (is another User 2 window already open?)");
        }
    }

    /** Reads one User 1 window's messages until it disconnects. */
    private void readFrom(Socket client) {
        try {
            DataInputStream in = new DataInputStream(client.getInputStream());
            while (running) {
                String msg = in.readUTF(); // blocks until a message arrives
                Platform.runLater(() -> ChatBubble.addReceived(vbox_messages, "User 1", msg));
            }
        } catch (IOException e) {
            if (running) status("User 1 disconnected.");
        } finally {
            clients.remove(client);
            outputs.remove(client);
            closeQuietly(client);
        }
    }

    private void sendMessage() {
        String text = tf_message.getText().trim();
        if (text.isEmpty()) return;

        if (clients.isEmpty()) {
            ChatBubble.addStatus(vbox_messages, "User 1 is not connected yet.");
            return;
        }
        for (Socket client : clients) {
            DataOutputStream o = outputs.get(client);
            if (o == null) continue;
            try {
                synchronized (o) {
                    o.writeUTF(text);
                    o.flush();
                }
            } catch (IOException e) {
                ChatBubble.addStatus(vbox_messages, "Could not send: " + e.getMessage());
            }
        }
        ChatBubble.addSent(vbox_messages, text);
        tf_message.clear();
    }

    /** Called by MainController when the window closes. */
    public void shutdown() {
        running = false;
        for (Socket client : clients) closeQuietly(client);
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {
        }
    }

    private void status(String text) {
        Platform.runLater(() -> ChatBubble.addStatus(vbox_messages, text));
    }

    private static void closeQuietly(Socket s) {
        try {
            if (s != null) s.close();
        } catch (IOException ignored) {
        }
    }
}
