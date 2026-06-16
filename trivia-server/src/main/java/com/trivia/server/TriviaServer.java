package com.trivia.server;

import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TriviaServer {
    private static Map<String, List<ClientHandler>> categoryRooms = new HashMap<>();

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(8080)) {
            // We'll generate questions inside the GameRoom now so they match the category
            System.out.println("Server Live on 8080...");
            
           while (true) {
    ClientHandler handler = new ClientHandler(server.accept());
    
    String chosenCategory = handler.readCategory(); // First line from UI
    handler.readPlayerName();                       // Second line from UI
    
    joinRoom(chosenCategory, handler);
}
        } catch (Exception e) { 
            e.printStackTrace(); 
        }
    }

    public static synchronized void joinRoom(String category, ClientHandler player) {
        // If no one has picked this category yet, create the list
        categoryRooms.putIfAbsent(category, new ArrayList<>());
        
        List<ClientHandler> room = categoryRooms.get(category);
        room.add(player);
        
        // Set the player number (1, 2, 3, or 4) based on their spot in this room
        player.setPlayerNumber(room.size());
        
        System.out.println(player.getPlayerName() + " joined " + category + " (" + room.size() + "/4)");

        if (room.size() >= 4) {
            System.out.println("Room for " + category + " is full. Starting Game...");
            
            // Start the game with these 4 specific players
            new Thread(new GameRoom(new ArrayList<>(room), category)).start();
            
            // Clear the waiting room for the next group
            room.clear();
        }
    }
}