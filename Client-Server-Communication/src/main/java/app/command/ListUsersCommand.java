package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;

public class ListUsersCommand implements ChatCommand {
    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        sender.getLogger().log(sender.getNickName() + " use command /list");

        StringBuilder message = new StringBuilder("Online users: ");
        for (Server.ConnectionHandler connection : sender.getServer().getConnections()) {
            message.append("\n").append(connection.getNickName());
        }

        // Send message
        sender.sendMessage(message.toString());
    }
}
