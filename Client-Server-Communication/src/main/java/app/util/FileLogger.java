package app.util;

import java.io.IOException;
import java.io.PrintWriter;

public class FileLogger {
    private final String logFileName;

    public FileLogger(String logFileName){
        this.logFileName = logFileName;
    }

    public synchronized void log(String message){
        String timestampedMessage = String.format("[%s] %s", java.time.LocalTime.now(), message);
        System.out.println(timestampedMessage);
        try (PrintWriter logWriter = new PrintWriter(new java.io.FileWriter(logFileName, true))) {
            logWriter.println(timestampedMessage);
        } catch (IOException e) {
            System.out.println("Failed to write to " + logFileName + ".");
        }
    }

    public String getLogFileName() {
        return logFileName;
    }
}
