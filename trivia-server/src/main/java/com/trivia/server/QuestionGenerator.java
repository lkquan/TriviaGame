package com.trivia.server;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

import org.json.JSONArray;
import org.json.JSONObject;

public class QuestionGenerator {
    public List<Question> generateQuestions(int count, String category) {
        List<Question> questions = new ArrayList<>();

        try {
            // Normalize category string for API URL compatibility
            String categoryParam = category.toLowerCase().trim().replace(" ", "_");
            
            // Build the dynamic URL using the specific API v2 schema
            String urlString = "https://the-trivia-api.com/v2/questions?limit=" + count + "&categories=" + categoryParam;
            URL url = new URL(urlString);
            
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            
            // Set User-Agent to mimic a browser and prevent potential handshake blocks
            conn.setRequestProperty("User-Agent", "Mozilla/5.0"); 
            
            conn.connect();
            
            // Check for a successful HTTP 200 OK response
            if (conn.getResponseCode() == 200) {
                StringBuilder responseData = new StringBuilder();
                Scanner scanner = new Scanner(url.openStream());
                
                while (scanner.hasNext()) {
                    responseData.append(scanner.nextLine());
                }
                scanner.close();

                // Parse the JSON array returned by The Trivia API
                JSONArray results = new JSONArray(responseData.toString());

                for (int i = 0; i < results.length(); i++) {
                    JSONObject item = results.getJSONObject(i);
                    
                    // Access nested "question" object to get the prompt text
                    String questionText = item.getJSONObject("question").getString("text");
                    String correctStr = item.getString("correctAnswer");
                    JSONArray incorrectArr = item.getJSONArray("incorrectAnswers");
                    
                    // Put all answers into a List so we can shuffle them
                    List<String> optionsList = new ArrayList<>();
                    optionsList.add(correctStr);
                    optionsList.add(incorrectArr.getString(0));
                    optionsList.add(incorrectArr.getString(1));
                    optionsList.add(incorrectArr.getString(2));
                    
                    // Randomize the order of the answers
                    Collections.shuffle(optionsList);
                    
                    // Find out where the correct answer landed after the shuffle
                    int correctIndex = optionsList.indexOf(correctStr);
                    
                    // Map that index to the corresponding letter for the UI
                    String[] letterMap = {"A", "B", "C", "D"};
                    String actualCorrectLetter = letterMap[correctIndex];
                    
                    // Convert the List back to an Array for the Question constructor
                    String[] options = optionsList.toArray(new String[0]);
                    
                    // Instantiate the Question object with the dynamic letter
                    Question q = new Question(questionText, options, actualCorrectLetter);
                    
                    questions.add(q);
                }
            } else {
                System.err.println("API Server returned Error Code: " + conn.getResponseCode());
            }
        } catch (Exception e) {
            System.err.println("Failed to fetch questions for category: " + category);
            e.printStackTrace();
        }

        return questions;
    }
}