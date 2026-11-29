package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;

public class ListUsersCommand implements ChatCommand {
    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        sender.getLogger().log(sender.getNickName() + " use command /list");

        StringBuilder message = new StringBuilder("Online users: ");
        for (String nick : sender.getChatMediator().getOnlineUsers()) {
            message.append("\n").append(nick);
        }
        sender.sendMessage(message.toString());
    }
}
