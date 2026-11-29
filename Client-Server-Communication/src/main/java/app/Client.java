package app;

import app.util.FileLogger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Objects;

public class Client implements Runnable{
    
    private Socket clientSocket;
    private BufferedReader in;
    private PrintWriter out;
    private boolean working;
    private final FileLogger logger = new FileLogger("client.log");

    public Client(){
        working = true;
    }

    @Override
    public void run(){
        
        try {
            // Connect to the server
            clientSocket = new Socket("127.0.0.1", 12345);
            logger.log("Connected to the server!");
            logger.log("type '/help' see the available commands !");

            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            out = new PrintWriter(clientSocket.getOutputStream(), true);

            // Added inputHandler to the client
            InputHandler handler = new InputHandler();
            Thread t = new Thread(handler);
            t.start();

            // Reciving messages from server
            String serverMessages;
            while ((serverMessages = in.readLine()) != null && working) {
                System.out.println(serverMessages);
                if(Objects.equals(serverMessages, "quit")){
                    out.println(serverMessages);
                    in.close();
                    out.close();
                    shutdown();
                    break;
                }
            }
            logger.log("exiting");
            shutdown(); 

        } catch (IOException e) {
            logger.log("Connection failed!");
        }

    }

    public void shutdown(){
        if (!working) return;
        working = false;
        try {
            logger.log("Disconnected from server");
            if (in != null) in.close();
            if (out != null) out.close();
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            // Ignorujemy przy zamykaniu
        }
    }

    public class InputHandler implements Runnable {

        @Override
        public void run() {

            try {
                // User Input
                BufferedReader inputReader = new BufferedReader(new InputStreamReader(System.in));

                while(working){
                    String message = inputReader.readLine();
                    // what to do
                    if (Objects.equals(message, "/quit")){
                        out.println(message);
                        inputReader.close();
                        shutdown();
                        break;
                    }else{
                        // Broadcast message
                        out.println(message);
                    }
                }

            } catch (IOException e) {
                shutdown();
            }
        }
    
        
    }


    public static void main(String[] args) {
        Client client = new Client();

        client.run();
    }
}
