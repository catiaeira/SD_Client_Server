import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import Cache.AgregacaoCache;
import Cache.SerieCache;
import utils.UserManager;
import workers.LoginRegistoHandler;

public class Main {
    public static void main(String[] args) {
        final int MAX_DAYS = 5;
        SerieCache serieCache = new SerieCache(MAX_DAYS);
        AgregacaoCache agregacaoCache = new AgregacaoCache(serieCache);

        try (ServerSocket ss = new ServerSocket(12345)) {
            atenderClientes(ss);
        }
        catch (IOException ioe) {
            System.out.println("Failed to initialize server socket");
        }
    }

    private static void atenderClientes(ServerSocket ss) {

        Socket s = null;
        UserManager users = new UserManager();
        users.addUser("admin", "admin");

        while(true) {
            try {
                s = ss.accept();
            }
            catch (IOException ioe) {
                System.out.println("Failed to accept a connection");
                return;
            }

            System.out.println("Nova conexão");
            Thread t = new Thread(new LoginRegistoHandler(s, 2, users));
            t.start();
        }
    }
}
