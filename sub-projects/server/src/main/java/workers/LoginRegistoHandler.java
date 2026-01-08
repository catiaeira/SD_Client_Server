package workers;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

import utils.BQueue;
import utils.Request;
import utils.UserManager;

public class LoginRegistoHandler implements Runnable {
    
    private Socket socket;
    private UserManager users;
    private BQueue<Request> queue;

    public LoginRegistoHandler(Socket socket, int workers, UserManager users) {
        this.socket = socket;
        this.users = users;
    }

    public void run() {
        DataInputStream dis = null;
        DataOutputStream dos = null;
        
        try {
            dis = new DataInputStream(new BufferedInputStream(this.socket.getInputStream()));
            dos = new DataOutputStream(new BufferedOutputStream(this.socket.getOutputStream()));
        }
        catch (IOException ioe) {
            System.out.println("Failed to get socket streams");
        }

        // primeiro faz-se a autenticação/registo do cliente e só depois é que se instanciam
        // as threads de respostas e a de escrita

        Request r = null;
        try {
            r = Request.deserialize(dis);
        }
        catch (IOException ioe) {
            System.out.println("Erro ao desserializar um request");
            return;
        }

        if(!(r.tipo == 1 || r.tipo == 2)) {
            try {
                enviarErro(r, dos);
            }
            catch (IOException ioe) {
                System.out.println("Erro ao escrever no socket");
                return;
            }
        }
        else {
            try {
                enviarResposta(0, dos);
            }
            catch (IOException ioe) {
                System.out.println("Failed to send things");
            }
            System.out.println("Pedido de login/registo recebido com sucesso!");
        }

        

        // É PRECISO TER UMA BQ PARA OS WORKERS LEREM OS PEDIDOS E UMA BQ PARA OS WORKERS ESCREVEREM AS RESPOSTAS
        // ESTA LOGINREGISTOHANDLER VAI PROCESSAR O LOGIN DO GAJO E FICAR À ESCUTA DE PEDIDOS
        // PROVAVELMENTE TER OUTRA THREAD A TRATAR DAS ESCRITAS
    }

    private static void enviarErro(Request r, DataOutputStream dos) throws IOException {
        dos.writeInt(r.id);
        dos.writeBoolean(false);
        dos.flush();
    }

    private static void enviarResposta(int id, DataOutputStream dos) throws IOException {
        dos.writeInt(id);
        dos.writeBoolean(true);
        dos.writeBoolean(true);
        dos.flush();
    }
}
