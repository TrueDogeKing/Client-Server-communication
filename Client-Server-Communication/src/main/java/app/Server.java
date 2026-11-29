package app;

import app.command.*;
import app.command.interfaceCommand.ChatCommand;
import app.mediator.ChatRoom;
import app.mediator.interfaceMediator.ChatMediator;
import app.repository.iterface.UserRepository;
import app.service.AuthService;
import app.util.FileLogger;
import app.util.PasswordHasher;
import lombok.Getter;
import lombok.Setter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server implements Runnable{

    private ServerSocket server;
    // Logger
    private final FileLogger logger = new FileLogger("server.log");
    // Password Hassher
    private final PasswordHasher passwordUtils = new PasswordHasher();
    // Offline users
    private java.util.Map<String, List<String>> offlineMessages = new java.util.concurrent.ConcurrentHashMap<>();
    // User Repository
    private final UserRepository userRepository;
    // Working server
    private boolean working;
    // Thread pool of connections
    private ExecutorService pool;
    private ChatRoom chatRoom;
    private final AuthService authService;
    private final Map<String, ChatCommand> commands = new HashMap<>();

    public Server() {
        this(new app.repository.FileUserRepository("users.txt", new FileLogger("server.log")));
    }

    public Server(UserRepository userRepository){
        this.working = true;
        this.userRepository = userRepository;
        this.chatRoom = new ChatRoom(userRepository, logger);
        this.authService = new AuthService(userRepository, passwordUtils, logger);
        commands.put("/nick", new NickCommand(userRepository));
        commands.put("/quit", new ShutdownCommand());
        commands.put("/help", new HelpCommand());
        commands.put("/list", new ListUsersCommand());
        commands.put("/msg", new PrivateMessageCommand());
    }

    private void startConsoleListener() {
        Thread consoleThread = new Thread(() -> {
            try (BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in))) {
                while (working) {
                    String input = consoleReader.readLine();
                    if ("exit".equalsIgnoreCase(input)) {
                        logger.log("Server shutdown initiated via console");
                        shutdown();
                        break;
                    }
                }
            } catch (IOException e) {
                logger.log("Console listener error: " + e.getMessage());
            }
        });
        consoleThread.setDaemon(true);
        consoleThread.start();
    }

    @Override
    public void run() {
        try {
            // Setting server on port
            server = new ServerSocket(12345);
            logger.log("Server started on port 12345");
            pool = Executors.newCachedThreadPool();

            // Start console listener for shutdown command
            startConsoleListener();

            while (working) {
                // Server accept connections
                Socket clientSocket = server.accept();

                // Adding connection
                ConnectionHandler handler = new ConnectionHandler(clientSocket, authService, commands);
                chatRoom.registerClient(handler);
                pool.execute(handler);
            }
        } catch (IOException e) {
            shutdown();
        }
    }

    // Shutdown Server
    public void shutdown(){
        working = false;
        try {
            if (chatRoom != null) {
                chatRoom.shutdownAllClients();
            }
            if (pool != null && !pool.isShutdown()) {
                pool.shutdownNow(); // przerywa wątki oczekujące na readLine()
            }
            if (server != null && !server.isClosed()) {
                server.close();
            }
            logger.log("Server stopped.");
        } catch (IOException e) {
            logger.log("Error during server shutdown: " + e.getMessage());
        }
    }

    // Public Inner Class that hanle connections
    public class ConnectionHandler implements Runnable{
        private Socket clientSocket;
        // Getting information
        private BufferedReader in;
        // Sending information
        private PrintWriter out;
        // User nickName
        @Getter
        @Setter
        private String nickName;
        private volatile boolean connected = true;
        private final Map<String, ChatCommand> commands;
        private final AuthService authService;

        public ConnectionHandler(Socket clientSocket, AuthService authService, Map<String, ChatCommand> commands) {
            this.clientSocket = clientSocket;
            this.authService = authService;
            this.commands = commands;
        }

        @Override
        public void run(){
            try {
                out = new PrintWriter(clientSocket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

                // Delegacja odpowiedzialności autoryzacji do AuthService
                nickName = authService.authenticate(in, out);
                if (nickName == null) {
                    shutdown();
                    return;
                }

                chatRoom.deliverOfflineMessages(this);
                logger.log(nickName + " connected!");
                chatRoom.broadcast(nickName + " joined the server!");

                String message;
                while (connected && (message = in.readLine()) != null) {
                    handleIncomingMessage(message);
                }
            } catch (IOException e) {
                logger.log("Connection lost with " + nickName);
            } finally {
                shutdown();
            }
        }

        private void handleIncomingMessage(String message) {
            if (message.startsWith("/")) {
                String[] parts = message.split(" ", 2);
                ChatCommand command = commands.get(parts[0]);
                if (command != null) {
                    command.execute(this, parts.length > 1 ? parts[1] : "");
                } else {
                    sendMessage("Unknown command. Type /help for available commands.");
                }
            } else {
                chatRoom.broadcast(nickName + ": " + message);
                logger.log(nickName + " sent message: " + message);
            }
        }

        public void shutdown(){
            if (!connected) return;
            connected = false;

            try {
                chatRoom.removeClient(this);
                if (out != null) {
                    sendMessage("quit");
                    out.close();
                }
                if (in != null) {
                    in.close();
                }
                if (clientSocket != null && !clientSocket.isClosed()) {
                    logger.log("Shutting down connection for: " + nickName);
                    clientSocket.close();
                }
            } catch (IOException e) {
                logger.log("Error closing connection for " + nickName + ": " + e.getMessage());
            }
        }

        // Sending message
        public void sendMessage(String message){
            out.println(message);
        }

        public FileLogger getLogger() {
            return logger;
        }

        public ChatMediator getChatMediator(){
            return chatRoom;
        }
    }

    // Running server
    public static void main(String[] args) {

        FileLogger logger = new FileLogger("server.log");
        UserRepository repo = new app.repository.FileUserRepository("users.txt", logger);
        Server server = new Server(repo);
        server.run();
        
    }
}
