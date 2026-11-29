package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;

public class HelpCommand implements ChatCommand {
    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        sender.getLogger().log(sender.getNickName() + " use command /help");
        sender.sendMessage("Available commands:");
        sender.sendMessage(" /nick <newNickname> - Change your nickname.");
        sender.sendMessage(" /quit - Quit the chat and disconnect from the server.");
        sender.sendMessage(" /help - Show this help message.");
        sender.sendMessage(" /list - Show list of online users.");
        sender.sendMessage(" /msg <nickname> <message> - Send a private message to a specific user.");
    }
}
