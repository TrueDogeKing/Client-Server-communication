package app.command;

import app.Server;
import app.command.interfaceCommand.ChatCommand;
import app.repository.iterface.UserRepository;

public class NickCommand implements ChatCommand {
    private final UserRepository userRepository;

    public NickCommand(UserRepository userRepository){
        this.userRepository = userRepository;
    }

    @Override
    public void execute(Server.ConnectionHandler sender, String args) {
        String oldNick = sender.getNickName();
        sender.getLogger().log(oldNick + " use command /nick");

        // walidacja
        if (args == null || args.trim().isEmpty()) {
            sender.sendMessage("Your input was bad. Usage: /nick <newNickname>");
            sender.getLogger().log(oldNick + " failed to change nickname!");
            return;
        }

        String newNick = args.trim();
        // sprawdzenie czy nick istnieje
        if (userRepository.userExists(newNick)) {
            sender.sendMessage("This nickname is already taken.");
            return;
        }

        // zmiana nicku
        if (userRepository.updateUsername(oldNick, newNick)) {
            sender.getChatMediator().broadcast(oldNick + " changed their nickname to " + newNick);
            sender.getLogger().log(oldNick + " changed their nickname to " + newNick);
            sender.sendMessage("You successfully changed your nickname to " + newNick);
            sender.setNickName(newNick);
        } else {
            sender.sendMessage("Failed to change nickname.");
        }
    }
}
