package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;

import java.io.IOException;

public class ShutdownCommand implements ChatCommand {
    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        String nick = sender.getNickName();
        sender.getLogger().log(nick + " used command /quit");
        sender.shutdown();
        sender.getChatMediator().broadcast(nick + " left the server!");
        sender.getLogger().log(nick + " left the server!");
    }
}
