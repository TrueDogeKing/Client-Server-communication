package app.mediator.interfaceMediator;

import app.Server;

import java.util.List;

public interface ChatMediator {
    void registerClient(Server.ConnectionHandler client);
    void removeClient(Server.ConnectionHandler client);
    void broadcast(String message);
    void sendPrivateMessage(Server.ConnectionHandler sender, String targetNick, String message);
    List<String> getOnlineUsers();
    void deliverOfflineMessages(Server.ConnectionHandler client);
}
