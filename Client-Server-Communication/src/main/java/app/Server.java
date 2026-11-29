package app;

import app.command.*;
import app.command.interfaceCommand.ChatCommand;
import app.repository.iterface.UserRepository;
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
    // Connected clinents
    @Getter
    private List<ConnectionHandler> connections;
    // Offline users
    @Getter
    private java.util.Map<String, List<String>> offlineMessages = new java.util.concurrent.ConcurrentHashMap<>();
    // User Repository
    private final UserRepository userRepository;
    // Working server
    private boolean working;
    // Thread pool of connections
    private ExecutorService pool;

    public Server() {
        this(new app.repository.FileUserRepository("users.txt", new FileLogger("server.log")));
    }

    public Server(UserRepository userRepository){
        connections = new CopyOnWriteArrayList<>();
        working = true;
        this.userRepository = userRepository;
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

    // Sending message to all connections
    public void broadcast(String message){
        for(ConnectionHandler connection : connections){
            if(connection != null){
                connection.sendMessage(message);
            }
        }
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
                ConnectionHandler handler = new ConnectionHandler(clientSocket);
                connections.add(handler);
                pool.execute(handler);
            }
        } catch (IOException e) {
            shutdown();
        }
    }

    // Shutdown Server
    public void shutdown(){
        try {
            working = false;
            pool.shutdown();
            if(!server.isClosed()){
                server.close();
            }
            // If server stop working all connections will shutdown
            for (ConnectionHandler connection : connections){
                logger.log("Shutting down connection for: " + connection.nickName);
                connection.shutdown();
            }
        } catch (IOException e) {
            // Ingmoring exception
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
        private String nickName;private final Map<String, ChatCommand> commands = new HashMap<>();

        public ConnectionHandler(Socket clientSocket) {
            this.clientSocket = clientSocket;
            commands.put("/nick", new NickCommand(userRepository));
            commands.put("/quit", new ShutdownCommand());
            commands.put("/help", new HelpCommand());
            commands.put("/list", new ListUsersCommand());
            commands.put("/msg", new PrivateMessageCommand(userRepository));
        }

        @Override
        public void run(){
            try {
                // Initializing in and out
                out = new PrintWriter(clientSocket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

                // server entry login or register
                Registration();
                UnreadMessages();

                logger.log(nickName + " connected!");
                broadcast(nickName + " join to server!");

                // Waiting for a new message
                String message;
                // Proccesing when message is not null
                while ((message = in.readLine()) != null) {
                    if (message.startsWith("/")) {
                        String[] parts = message.split(" ", 2);
                        ChatCommand command = commands.get(parts[0]);
                        if (command != null) {
                            command.execute(this, parts.length > 1 ? parts[1] : "");
                            if ("/quit".equals(parts[0])) break;
                        } else {
                            sendMessage("unknown command");
                        }
                    } else {
                        broadcast(nickName + ": " + message);
                        logger.log(nickName + " send message: " + message);
                    }
                }
            } catch (IOException e) {
                shutdown();
            }
        }

        public void shutdown(){
            sendMessage("quit");
            try {
                connections.remove(this);
                if (in != null) in.close();
                if (out != null) out.close();

                if (clientSocket != null && !clientSocket.isClosed()) {
                    logger.log("Shutting down connection for: " + nickName);
                    clientSocket.close();
                }
            } catch (IOException e) {
                // Ignoring exception
            }
        }

        // Sending message
        public void sendMessage(String message){
            out.println(message);
        }

        private void UnreadMessages(){
            sendMessage("Unread messages:");
            if (offlineMessages.containsKey(nickName)) {
                List<String> pending = offlineMessages.get(nickName);
                for (String msg : pending) {
                    sendMessage(" [Offline] " + msg);
                }
                offlineMessages.remove(nickName);
                logger.log("Delivered offline messages to " + nickName);
            }

        }

        private void Registration() {
            while (true) {
                try {
                    out.println("Welcome! Type 1 to [Login] or 2 to [Register]: ");
                    String choice = in.readLine();

                    if ("1".equals(choice)) {
                        out.println("Enter username:");
                        String username = in.readLine();
                        out.println("Enter password:");
                        String plainPassword = in.readLine();
                        String hashedPassword = passwordUtils.hash(plainPassword);

                        if (userRepository.validateLogin(username, hashedPassword)) {
                            nickName = username;
                            out.println("Login successful! Welcome, " + nickName);
                            logger.log(nickName + " logged in.");
                            break;
                        } else {
                            out.println("Login failed. Try again.");
                        }

                    } else if ("2".equals(choice)) {
                        out.println("Choose a username:");
                        String username = in.readLine();
                        out.println("Choose a password:");
                        String plainPassword = in.readLine();
                        String hashedPassword = passwordUtils.hash(plainPassword);

                        if (userRepository.registerUser(username, hashedPassword)) {
                            nickName = username;
                            out.println("Registration successful! Welcome, " + nickName);
                            logger.log(nickName + " registered and joined.");
                            break;
                        } else {
                            out.println("Username already exists. Try again.");
                        }

                    } else {
                        out.println("Invalid choice. Type 1 to [Login] or 2 to [Register].");
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }

            }

        }

        public FileLogger getLogger() {
            return logger;
        }

        public Server getServer() {
            return Server.this;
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
