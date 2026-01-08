import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import utils.UserManager;
import workers.LoginRegistoHandler;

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
