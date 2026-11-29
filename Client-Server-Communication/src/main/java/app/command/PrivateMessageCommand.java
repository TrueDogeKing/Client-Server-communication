package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;
import app.repository.iterface.UserRepository;

import java.util.ArrayList;

public class PrivateMessageCommand implements ChatCommand {
    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        // walidacja
        if (args == null || args.split(" ", 2).length < 2) {
            sender.sendMessage("Invalid command. Use: /msg <username> <message>");
            return;
        }

        String[] parts = args.split(" ", 2);
        sender.getChatMediator().sendPrivateMessage(sender, parts[0], parts[1]);
    }
}
