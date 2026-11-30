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
import java.net.Socket;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Chat window for "User 1". It is the client: it connects to User 2's server
 * on localhost. If User 2 is not open yet it keeps retrying every second.
 * A background thread reads incoming messages so the window never freezes.
 */
public class ClientView implements Initializable {

    private static final String HOST = "localhost";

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

    private volatile Socket socket;
    private volatile DataOutputStream out;
    private volatile boolean running = true;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        ChatBubble.autoScroll(sp_main, vbox_messages);
        button_send.setOnAction(e -> sendMessage());
        tf_message.setOnAction(e -> sendMessage()); // Enter key sends too

        Thread clientThread = new Thread(this::runClient, "chat-client");
        clientThread.setDaemon(true);
        clientThread.start();
    }

    private void runClient() {
        status("Connecting to User 2 on " + HOST + ":" + ServerView.CHAT_PORT + "...");
        boolean toldWaiting = false;

        while (running) {
            Socket s;
            try {
                s = new Socket(HOST, ServerView.CHAT_PORT);
            } catch (IOException e) {
                if (!toldWaiting) {
                    status("User 2 is not online yet. Retrying...");
                    toldWaiting = true;
                }
                pause(1000);
                continue;
            }

            socket = s;
            toldWaiting = false;
            try {
                out = new DataOutputStream(s.getOutputStream());
                status("Connected to User 2!");
                DataInputStream in = new DataInputStream(s.getInputStream());
                while (running) {
                    String msg = in.readUTF(); // blocks until a message arrives
                    Platform.runLater(() -> ChatBubble.addReceived(vbox_messages, "User 2", msg));
                }
            } catch (IOException e) {
                if (running) status("Lost connection to User 2. Reconnecting...");
            } finally {
                out = null;
                closeQuietly(s);
            }
            pause(1000);
        }
    }

    private void sendMessage() {
        String text = tf_message.getText().trim();
        if (text.isEmpty()) return;

        DataOutputStream o = out;
        if (o == null) {
            ChatBubble.addStatus(vbox_messages, "Not connected to User 2 yet.");
            return;
        }
        try {
            o.writeUTF(text);
            o.flush();
            ChatBubble.addSent(vbox_messages, text);
            tf_message.clear();
        } catch (IOException e) {
            ChatBubble.addStatus(vbox_messages, "Could not send: " + e.getMessage());
        }
    }

    /** Called by MainController when the window closes. */
    public void shutdown() {
        running = false;
        closeQuietly(socket);
    }

    private void status(String text) {
        Platform.runLater(() -> ChatBubble.addStatus(vbox_messages, text));
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void closeQuietly(Socket s) {
        try {
            if (s != null) s.close();
        } catch (IOException ignored) {
        }
    }
}
