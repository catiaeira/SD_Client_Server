import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import Cache.AgregacaoCache;
import Cache.SerieCache;
import utils.BQueue;
import utils.Mensagem;
import utils.UserManager;
import workers.LoginRegistoHandler;
import workers.RequestHandler;

public class Main {
    public static void main(String[] args) {
        final int MAX_DAYS = 5;
        SerieCache serieCache = new SerieCache(MAX_DAYS);
        AgregacaoCache agregacaoCache = new AgregacaoCache(serieCache);

        try (ServerSocket ss = new ServerSocket(12345)) {
            atenderClientes(ss, agregacaoCache);
        }
        catch (IOException ioe) {
            System.out.println("Failed to initialize server socket");
        }
    }

    private static void atenderClientes(ServerSocket ss, AgregacaoCache agregacaoCache) {

        Socket s = null;
        UserManager users = new UserManager();
        users.addUser("admin", "admin");

        int maxWorkers = 10;
        Thread[] workers = new Thread[maxWorkers];
        BQueue<Mensagem> requestQueue = new BQueue<>(1000);
        for(int i = 0; i < maxWorkers; i++) {
            workers[i] = new Thread(new RequestHandler(requestQueue, agregacaoCache));
            workers[i].start();
        }

        while(true) {
            try {
                s = ss.accept();
            }
            catch (IOException ioe) {
                System.out.println("Failed to accept a connection");
                return;
            }

            System.out.println("Nova conexão");
            Thread t = new Thread(new LoginRegistoHandler(s, users, requestQueue));
            t.start();
        }
    }
}
