package app.mediator;

import app.Server;
import app.mediator.interfaceMediator.ChatMediator;
import app.repository.iterface.UserRepository;
import app.util.FileLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatRoom implements ChatMediator {
    private final List<Server.ConnectionHandler> activeClients = new CopyOnWriteArrayList<>();
    private final Map<String, List<String>> offlineMessages = new ConcurrentHashMap<>();
    private final UserRepository userRepository;
    private final FileLogger logger;

    public ChatRoom(UserRepository userRepository, FileLogger fileLogger){
        this.userRepository = userRepository;
        this.logger = fileLogger;
    }

    @Override
    public void registerClient(Server.ConnectionHandler client) {
        activeClients.add(client);
    }

    @Override
    public void removeClient(Server.ConnectionHandler client) {
        activeClients.remove(client);
    }

    @Override
    public void broadcast(String message) {
        for (Server.ConnectionHandler client : activeClients) {
            if (client != null) {
                client.sendMessage(message);
            }
        }
    }

    @Override
    public void sendPrivateMessage(Server.ConnectionHandler sender, String targetNick, String message) {
        String senderNick = sender.getNickName();
        logger.log(senderNick + " sent private message to " + targetNick);

        for (Server.ConnectionHandler client : activeClients) {
            if (targetNick.equals(client.getNickName())) {
                client.sendMessage("[PM from " + senderNick + "] " + message);
                sender.sendMessage("[PM to " + targetNick + "] " + message);
                logger.log(targetNick + " received private message from " + senderNick);
                return;
            }
        }

        if (userRepository.userExists(targetNick)) {
            offlineMessages.putIfAbsent(targetNick, new ArrayList<>());
            offlineMessages.get(targetNick).add("[PM from " + senderNick + "] " + message);
            sender.sendMessage("User " + targetNick + " is offline. Message will be delivered when they return.");
            logger.log("Stored offline message for " + targetNick + " from " + senderNick);
        } else {
            sender.sendMessage("User " + targetNick + " doesn't exist.");
        }
    }

    @Override
    public List<String> getOnlineUsers() {
        List<String> usernames = new ArrayList<>();
        for (Server.ConnectionHandler client : activeClients) {
            if (client.getNickName() != null) {
                usernames.add(client.getNickName());
            }
        }
        return usernames;
    }

    @Override
    public void deliverOfflineMessages(Server.ConnectionHandler client) {
        String nick = client.getNickName();
        client.sendMessage("Unread messages:");
        if (offlineMessages.containsKey(nick)) {
            for (String msg : offlineMessages.get(nick)) {
                client.sendMessage(" [Offline] " + msg);
            }
            offlineMessages.remove(nick);
            logger.log("Delivered offline messages to " + nick);
        }
    }

    public void shutdownAllClients() {
        for (Server.ConnectionHandler client : activeClients) {
            logger.log("Shutting down connection for: " + client.getNickName());
            client.shutdown();
        }
    }
}
