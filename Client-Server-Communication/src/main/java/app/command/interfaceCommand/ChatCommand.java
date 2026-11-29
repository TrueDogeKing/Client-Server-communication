package app.command.interfaceCommand;

import app.Server;

public interface ChatCommand {
    void execute(Server.ConnectionHandler sender, String args);
}