package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;
import app.repository.iterface.UserRepository;

import java.util.ArrayList;

public class PrivateMessageCommand implements ChatCommand {
    private final UserRepository userRepository;

    public PrivateMessageCommand(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        // walidacja
        if (args == null || args.split(" ", 2).length < 2) {
            sender.sendMessage("Invalid command. Use: /msg <username> <message>");
            return;
        }
        String[] parts = args.split(" ", 2);

        String targetNick = parts[0];
        String privateMsg = parts[1];
        String senderNick = sender.getNickName();


        sender.getLogger().log(senderNick + " sent private message to " + targetNick);

        boolean found=false;
        for (Server.ConnectionHandler connection : sender.getServer().getConnections()) {
            if (targetNick.equals(connection.getNickName())) {
                connection.sendMessage("[PM from " + senderNick + "] " + privateMsg);
                sender.sendMessage("[PM to " + targetNick + "] " + privateMsg);
                sender.getLogger().log(targetNick + " received private message from " + senderNick);
                found = true;
                break;
            }
        }

        if (userRepository.userExists(targetNick) && !found) {
            sender.getServer().getOfflineMessages().putIfAbsent(targetNick, new ArrayList<>());
            sender.getServer().getOfflineMessages().get(targetNick).add("[PM from " + senderNick + "] " + privateMsg);
            sender.sendMessage("User " + targetNick + " is offline. Message will be delivered when they return.");
            sender.getLogger().log("Stored offline message for " + targetNick + " from " + senderNick);
        } else if (!found) {
            sender.sendMessage("User " + targetNick + " doesn't exist.");
        }
    }
}
