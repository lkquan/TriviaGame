package com.trivia.server;

public class Question {
    public String question;
    public String[] options;
    public String correctAnswer;

    public Question(String question, String[] options, String correctAnswer) {
        this.question = question;
        this.options = options;
        this.correctAnswer = correctAnswer;
    }
}