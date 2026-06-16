package com.trivia.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.media.AudioClip;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

public class GameUI extends Application {
    private static final String SERVER_IP = "127.0.0.1";
    private static final int SERVER_PORT = 8080;

    private PrintWriter out;
    private BufferedReader in;
    
    // UI Elements
    private Label questionLabel;
    private Label timerLabel;
    private Button btnA, btnB, btnC, btnD;
    private Button btnYes, btnNo;
    private GridPane answerGrid;
    private HBox voteBox;

    private int secondsRemaining = 20;
    private Timeline timeline;

    private AudioClip timerSound;
    private AudioClip correctSound;
    private AudioClip wrongSound;

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("BuzzBrawl");

        // --- 1. TITLE ---
        Label titleLabel = new Label("⚡ BUZZBRAWL ⚡");
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 32px; -fx-font-weight: 900; -fx-font-family: 'Arial Black';");

        // --- 2. TIMER ---
        timerLabel = new Label("Time: 20");
        resetTimerStyle();

        // --- 3. QUESTION CARD ---
        questionLabel = new Label("Waiting for players...");
        questionLabel.setWrapText(true);
        questionLabel.setAlignment(Pos.TOP_CENTER);
        questionLabel.setMinHeight(160);
        questionLabel.setPrefWidth(450);
        questionLabel.setStyle(
            "-fx-background-color: #2C2C54; " +
            "-fx-background-radius: 20px; " +
            "-fx-padding: 20px; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 18px; " +
            "-fx-font-weight: bold;"
        );
        // Add a subtle shadow to the card
        DropShadow cardShadow = new DropShadow(10, Color.web("#000000", 0.5));
        questionLabel.setEffect(cardShadow);

        // Load Sounds
        try {
            timerSound = new AudioClip(getClass().getResource("/sounds/timer.mp3").toExternalForm());
            correctSound = new AudioClip(getClass().getResource("/sounds/correct.mp3").toExternalForm());
            wrongSound = new AudioClip(getClass().getResource("/sounds/wrong.mp3").toExternalForm());
        } catch (Exception e) {
            System.err.println("Note: Sound files not found. Game will run silently.");
        }

        // --- 4. ANSWER BUTTONS (2x2 Grid) ---
        btnA = createStyledButton("A", "#FF4C4C"); // Red
        btnB = createStyledButton("B", "#4DA6FF"); // Blue
        btnC = createStyledButton("C", "#FFD93D"); // Yellow
        btnD = createStyledButton("D", "#6EFFA3"); // Green

        answerGrid = new GridPane();
        answerGrid.setHgap(15);
        answerGrid.setVgap(15);
        answerGrid.setAlignment(Pos.CENTER);
        answerGrid.add(btnA, 0, 0);
        answerGrid.add(btnB, 1, 0);
        answerGrid.add(btnC, 0, 1);
        answerGrid.add(btnD, 1, 1);

        // --- 5. VOTING BUTTONS (YES/NO) ---
        btnYes = createStyledButton("YES", "#6EFFA3");
        btnNo = createStyledButton("NO", "#FF4C4C");
        
        voteBox = new HBox(20, btnYes, btnNo);
        voteBox.setAlignment(Pos.CENTER);
        voteBox.setVisible(false);
        voteBox.setManaged(false);

        // --- 6. MAIN LAYOUT ---
        VBox mainLayout = new VBox(20, titleLabel, timerLabel, questionLabel, answerGrid, voteBox);
        mainLayout.setPadding(new Insets(30));
        mainLayout.setAlignment(Pos.CENTER);
        // Dark Gradient Background
        mainLayout.setStyle("-fx-background-color: linear-gradient(to bottom, #1A1A2E, #16213E);");

        primaryStage.setScene(new Scene(mainLayout, 600, 650));
        primaryStage.setOnCloseRequest(e -> System.exit(0)); 
        primaryStage.show();

        connectToServer();
    }

    private Button createStyledButton(String text, String colorHex) {
        Button btn = new Button(text);
        btn.setPrefSize(160, 80);
        btn.setStyle(
            "-fx-background-color: " + colorHex + "; " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 22px; " +
            "-fx-font-weight: bold; " +
            "-fx-background-radius: 20px; " +
            "-fx-cursor: hand;"
        );

        // Drop Shadow
        DropShadow shadow = new DropShadow(5, 0, 4, Color.web("#000000", 0.6));
        btn.setEffect(shadow);

        // Hover Animations
        btn.setOnMouseEntered(e -> {
            btn.setScaleX(1.05);
            btn.setScaleY(1.05);
        });
        btn.setOnMouseExited(e -> {
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        });

        // Click Action & Anti-Cheat Lock
        btn.setOnAction(e -> {
            if (out != null) {
                out.println(text);
                questionLabel.setText(questionLabel.getText() + "\n\n👉 You locked in: " + text);
                disableAllButtons(); // Lock buttons until next round
            }
        });
        return btn;
    }

    private void disableAllButtons() {
        btnA.setDisable(true); btnB.setDisable(true);
        btnC.setDisable(true); btnD.setDisable(true);
        btnYes.setDisable(true); btnNo.setDisable(true);
    }

    private void enableAnswerButtons() {
        btnA.setDisable(false); btnB.setDisable(false);
        btnC.setDisable(false); btnD.setDisable(false);
    }

    private void enableVoteButtons() {
        btnYes.setDisable(false); btnNo.setDisable(false);
    }

    private void startCountdown() {
        if (timeline != null) timeline.stop();
        if (timerSound != null && timerSound.isPlaying()) timerSound.stop();
        
        secondsRemaining = 20;
        resetTimerStyle();
        if (timerSound != null) timerSound.play();

        timeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsRemaining--;
            timerLabel.setText("Time: " + secondsRemaining);
            
            // Dynamic Timer Styling (Turns Red & Grows when <= 5)
            if (secondsRemaining <= 5) {
                timerLabel.setStyle("-fx-text-fill: #FF4C4C; -fx-font-size: 28px; -fx-font-weight: 900;");
                timerLabel.setScaleX(1.1);
                timerLabel.setScaleY(1.1);
            }

            if (secondsRemaining <= 0) {
                timeline.stop();
                if (timerSound != null) timerSound.stop();
            }
        }));
        timeline.setCycleCount(20);
        timeline.play();
    }

    private void resetTimerStyle() {
        timerLabel.setText("Time: " + secondsRemaining);
        timerLabel.setStyle("-fx-text-fill: #FFD93D; -fx-font-size: 24px; -fx-font-weight: bold;");
        timerLabel.setScaleX(1.0);
        timerLabel.setScaleY(1.0);
    }

    private void stopTimer() {
        if (timeline != null) timeline.stop();
        if (timerSound != null && timerSound.isPlaying()) timerSound.stop();
    }

   private void connectToServer() {
        List<String> categories = Arrays.asList("Science", "History", "Geography", "Music");
        ChoiceDialog<String> catDialog = new ChoiceDialog<>("Science", categories);
        catDialog.setTitle("Welcome to BuzzBrawl");
        catDialog.setHeaderText("Select a Trivia Category:");
        Optional<String> catResult = catDialog.showAndWait();
        String selectedCategory = catResult.orElse("Science");

        TextInputDialog nameDialog = new TextInputDialog("Player");
        nameDialog.setTitle("Login");
        nameDialog.setHeaderText("Enter Username:");
        Optional<String> nameResult = nameDialog.showAndWait();
        String username = nameResult.orElse("Guest");

        try {
            Socket socket = new Socket(SERVER_IP, SERVER_PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            out.println(selectedCategory);
            out.println(username);

            new Thread(() -> {
                try {
                    String msg;
                    while ((msg = in.readLine()) != null) {
                        final String finalMsg = msg;
                        if (finalMsg.trim().isEmpty()) continue; // Skip blank lines
                        
                        Platform.runLater(() -> {
                            
                            // --- SMART TEXT & UI PARSER ---
                            if (finalMsg.contains("Would you like a rematch?")) {
                                answerGrid.setVisible(false); answerGrid.setManaged(false);
                                voteBox.setVisible(true); voteBox.setManaged(true);
                                enableVoteButtons();
                                startCountdown();
                                questionLabel.setText("🔄 " + finalMsg);
                            
                            } else if (finalMsg.contains("GAME STARTING")) {
                                voteBox.setVisible(false); voteBox.setManaged(false);
                                answerGrid.setVisible(true); answerGrid.setManaged(true);
                                questionLabel.setText("" + finalMsg);
                            
                            } else if (finalMsg.contains("ROUND") || finalMsg.contains("CURRENT STANDINGS") || finalMsg.contains("FINAL GAME OVER")) {
                                // Wipe the card clean for major state changes
                                questionLabel.setText(finalMsg);
                                if (finalMsg.contains("ROUND")) {
                                    enableAnswerButtons(); // Anti-cheat reset
                                    startCountdown();
                                }
                            } else {
                                // Accumulate normal lines (like A, B, C, D text) onto the card
                                questionLabel.setText(questionLabel.getText() + "\n" + finalMsg);
                            }

                            // Sound & Timer Checks
                            if (finalMsg.contains("Correct!")) {
                                stopTimer();
                                if (correctSound != null) correctSound.play();
                            } else if (finalMsg.contains("Incorrect") || finalMsg.contains("TIME IS UP")) {
                                stopTimer();
                                if (wrongSound != null) wrongSound.play();
                            }
                        });
                    }
                } catch (IOException e) { 
                    Platform.runLater(() -> questionLabel.setText(" Disconnected from server.")); 
                }
            }).start();

        } catch (IOException e) { 
            questionLabel.setText(" Server offline. Check if TriviaServer is running!"); 
        }
    }
}