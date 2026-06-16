package com.trivia.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class ClientHandler {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String playerName;
    private int score = 0;
    private int playerNumber; // Track if they are Player 1, 2, 3, or 4

    public ClientHandler(Socket socket) {
        this.socket = socket;
        try {
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) { 
            e.printStackTrace(); 
        }
    }

    // Server calls this first to see which lobby the player wants
    public String readCategory() throws IOException {
        return in.readLine(); 
    }

    // Server calls this second to get the name
    public void readPlayerName() throws IOException {
        this.playerName = in.readLine();
    }

    // Server uses this to assign the number (1-4)
    public void setPlayerNumber(int n) {
        this.playerNumber = n;
    }

    public void sendMessage(String msg) { 
        out.println(msg); 
    }

    // This stays exactly the same as your original code
    public String readAnswerWithTimeout(int ms) {
        try {
            socket.setSoTimeout(ms);
            String ans = in.readLine();
            socket.setSoTimeout(0); // Reset timeout to infinite
            return ans;
        } catch (SocketTimeoutException e) { 
            return "TIMEOUT"; 
        } catch (IOException e) { 
            return null; 
        }
    }

    public void addScore(int p) { this.score += p; }
    public int getScore() { return score; }
    
    // Returns "Player 1: Name" for the UI/Terminal
    public String getPlayerName() { 
        return "Player " + playerNumber + ": " + (playerName != null ? playerName : "Unknown"); 
    }

    public void resetScore() {
        this.score = 0;
    }
}