import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import utils.BQueue;
import utils.Mensagem;
import utils.UserManager;
import workers.LoginRegistoHandler;
import workers.RequestHandler;

public class Main {
    public static void main(String[] args) {
        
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

        int maxWorkers = 10;
        Thread[] workers = new Thread[maxWorkers];
        BQueue<Mensagem> requestQueue = new BQueue<>(1000);
        for(int i = 0; i < maxWorkers; i++) {
            workers[i] = new Thread(new RequestHandler(requestQueue));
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
