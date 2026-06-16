BuzzBrawl
A real-time, multiplayer trivia game built with Java, JavaFX, and Socket Programming. BuzzBrawl allows players to join themed lobbies, compete in 5-round trivia matches, and battle for the highest score using questions fetched dynamically from a live API.

Features
Multiplayer Lobby System: Players choose a category (Science, History, Geography, or Music) and are automatically grouped into rooms of 4.

Dynamic UI: A polished JavaFX interface featuring a 2x2 answer grid and smooth hover animations.

Urgency Timer: A 20-second countdown timer that turns red and grows when 5 seconds remain to heighten the tension.

Real-time Synchronization: Server-side synchronization ensures all players receive questions and see results at the exact same time.

Live Question API: Questions are fetched in real-time from The Trivia API, ensuring fresh content every session.

Rematch System: Players can vote for a rematch at the end of each game; a new match begins only if all players agree.

Tech Stack
Language: Java 17

GUI Framework: JavaFX 17

Networking: Java Sockets (TCP)

Build Tool: Maven

External API: The Trivia API v2 (JSON parsing via org.json)

Project Structure
Client Side (com.trivia.client)
GameUI.java: The main JavaFX application handling UI rendering, sound effects, and server communication.

TriviaClient.java: A lightweight console-based client for testing connectivity.

Server Side (com.trivia.server)
TriviaServer.java: The entry point that manages category-based rooms and player connections.

ClientHandler.java: Manages individual socket connections, score tracking, and input timeouts.

GameRoom.java: Implements game logic, including round management, broadcasting, and winner determination.

QuestionGenerator.java: Handles HTTP requests to the external trivia API and parses JSON responses.

Setup and Installation
Prerequisites
Java 17 or higher.

Maven installed.

1. Clone the Repository
Bash
git clone <your-repository-url>
cd buzzbrawl
2. Run the Server
The server must be running before any clients try to connect. It listens on port 8080.

Bash
mvn exec:java -Dexec.mainClass="com.trivia.server.TriviaServer"
3. Run the Client(s)
Launch multiple instances of the client to fill a room.

Bash
mvn javafx:run
How to Play
Lobby: Select a trivia category and enter your username.

Matchmaking: Once 4 players choose the same category, the game begins automatically.

Answering: You have 20 seconds to select A, B, C, or D. Once you click, your choice is locked.

Scoring: Correct answers award +10 points.

Winning: After 5 rounds, the player with the highest score is announced.

Assets
The project looks for audio files in src/main/resources/sounds/:

timer.mp3

correct.mp3

wrong.mp3

[!NOTE]
If these files are missing, the game will log a notification and run in silent mode.