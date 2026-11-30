package org.example.clientsevermsgexample;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Small helper shared by the two chat windows: builds the message bubbles
 * and keeps the chat scrolled to the newest message.
 */
public final class ChatBubble {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private ChatBubble() {
    }

    /** A message I sent: blue bubble on the right. */
    public static void addSent(VBox box, String text) {
        add(box, text, Pos.CENTER_RIGHT,
                "-fx-background-color: #0b84ff; -fx-text-fill: white;");
    }

    /** A message I received: grey bubble on the left. */
    public static void addReceived(VBox box, String from, String text) {
        add(box, from + ": " + text, Pos.CENTER_LEFT,
                "-fx-background-color: #e5e5ea; -fx-text-fill: black;");
    }

    /** Connection status line, centred and in grey italics. */
    public static void addStatus(VBox box, String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #777777; -fx-font-style: italic;");
        HBox row = new HBox(label);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(4));
        box.getChildren().add(row);
    }

    private static void add(VBox box, String text, Pos side, String colours) {
        Label label = new Label(text + "   " + LocalTime.now().format(TIME));
        label.setWrapText(true);
        label.setMaxWidth(280);
        label.setStyle(colours + " -fx-background-radius: 12; -fx-padding: 6 10 6 10;");
        HBox row = new HBox(label);
        row.setAlignment(side);
        row.setPadding(new Insets(3, 8, 3, 8));
        box.getChildren().add(row);
    }

    /** Scroll to the bottom whenever a new message makes the list taller. */
    public static void autoScroll(ScrollPane pane, VBox box) {
        box.heightProperty().addListener((obs, oldH, newH) -> pane.setVvalue(1.0));
    }
}
