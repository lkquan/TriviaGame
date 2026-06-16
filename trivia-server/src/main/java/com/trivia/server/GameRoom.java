package com.trivia.server;

import java.util.ArrayList;
import java.util.List;

public class GameRoom implements Runnable {
    private List<ClientHandler> players;
    private List<Question> questions;
    private String category;

    public GameRoom(List<ClientHandler> players, String category) {
        this.players = new ArrayList<>(players);
        this.category = category;
        QuestionGenerator qg = new QuestionGenerator();
        this.questions = qg.generateQuestions(5, category);
    }

    @Override
    public void run() {
        try {
            boolean keepPlaying = true;

            while (keepPlaying) {
                for (ClientHandler p : players) {
                    p.resetScore();
                }
                
                QuestionGenerator qg = new QuestionGenerator();
                this.questions = qg.generateQuestions(5, category);

                broadcast("--- GAME STARTING: " + category.toUpperCase() + " ---");

                for (int i = 0; i < questions.size(); i++) {
                    final Question q = questions.get(i);

                    broadcast("\n--- ROUND " + (i + 1) + " ---");
                    broadcast(q.question +
                            "\nA) " + q.options[0] +
                            "\nB) " + q.options[1] +
                            "\nC) " + q.options[2] +
                            "\nD) " + q.options[3]);

                    Thread[] threads = new Thread[players.size()];
                    
                    // 1. Create an array to hold the delayed messages
                    String[] roundResults = new String[players.size()];

                    for (int j = 0; j < players.size(); j++) {
                        final int index = j;
                        final ClientHandler p = players.get(j);
                        threads[j] = new Thread(() -> {
                            String ans = p.readAnswerWithTimeout(20000);

                            // 2. Silently store the result instead of sending it immediately
                            if ("TIMEOUT".equals(ans)) {
                                roundResults[index] = "TIME IS UP! The correct answer was " + q.correctAnswer;
                            } else if (ans != null && ans.trim().equalsIgnoreCase(q.correctAnswer)) {
                                p.addScore(10);
                                roundResults[index] = "Correct! +10 Points.";
                            } else {
                                roundResults[index] = "Incorrect! The correct answer was " + q.correctAnswer;
                            }
                        });
                        threads[j].start();
                    }

                    // Wait for all player threads to finish or time out
                    for (Thread t : threads) {
                        t.join();
                    }

                    // 3. THE REVEAL: Send everyone their results at the exact same time
                    for (int j = 0; j < players.size(); j++) {
                        players.get(j).sendMessage("\n" + roundResults[j]);
                    }

                    // Broadcast the standings
                    broadcast("\n--- CURRENT STANDINGS ---");
                    for (ClientHandler p : players) {
                        broadcast(p.getPlayerName() + ": " + p.getScore() + " pts");
                    }
                    broadcast("--------------------------\n");

                    Thread.sleep(3000); 
                }

                broadcast("--- FINAL GAME OVER ---");
                int highestScore = -1;
                List<String> winners = new ArrayList<>();

                for (ClientHandler p : players) {
                    if (p.getScore() > highestScore) {
                        highestScore = p.getScore();
                        winners.clear();
                        winners.add(p.getPlayerName());
                    } else if (p.getScore() == highestScore) {
                        winners.add(p.getPlayerName());
                    }
                }

                broadcast("\n==================================");
                if (winners.size() == 1) {
                    broadcast(" WINNER: " + winners.get(0) + " with " + highestScore + " points! ");
                } else {
                    String tieNames = String.join(", ", winners);
                    broadcast(" IT'S A TIE! Winners: " + tieNames + " with " + highestScore + " points! ");
                }
                broadcast("==================================\n");

                broadcast("\nWould you like a rematch? (Type YES or NO)");
                broadcast("You have 20 seconds to vote...");

                Thread[] voteThreads = new Thread[players.size()];
                boolean[] votes = new boolean[players.size()];

                for (int j = 0; j < players.size(); j++) {
                    final int index = j;
                    final ClientHandler p = players.get(j);
                    
                    voteThreads[j] = new Thread(() -> {
                        String vote = p.readAnswerWithTimeout(20000);
                        if (vote != null && vote.trim().equalsIgnoreCase("YES")) {
                            votes[index] = true;
                            p.sendMessage("Vote cast! Waiting for others...");
                        } else {
                            votes[index] = false;
                        }
                    });
                    voteThreads[j].start();
                }

                for (Thread t : voteThreads) {
                    t.join();
                }

                boolean allAgreed = true;
                for (boolean vote : votes) {
                    if (!vote) {
                        allAgreed = false;
                        break;
                    }
                }

                if (allAgreed) {
                    broadcast("\n All players agreed! Loading new questions...");
                    Thread.sleep(2000);
                } else {
                    broadcast("\n Rematch declined or someone timed out. Closing the room. Thanks for playing!");
                    keepPlaying = false; 
                }
            } 
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void broadcast(String msg) {
        for (ClientHandler p : players) {
            p.sendMessage(msg);
        }
    }
}