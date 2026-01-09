package workers;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

import utils.BQueue;
import utils.Mensagem;
import utils.Request;
import utils.Resposta;
import utils.UserManager;

public class LoginRegistoHandler implements Runnable {
    
    private Socket socket;
    private UserManager users;
    private DataInputStream dis;
    private DataOutputStream dos;
    private BQueue<Mensagem> sendQueue;
    private BQueue<Mensagem> requestQueue;

    public LoginRegistoHandler(Socket socket, UserManager users, BQueue<Mensagem> requestQueue) {
        this.socket = socket;
        this.users = users;
        try {
            this.dis = new DataInputStream(new BufferedInputStream(this.socket.getInputStream()));
            this.dos = new DataOutputStream(new BufferedOutputStream(this.socket.getOutputStream()));
        }
        catch (IOException ioe) {
            System.out.println("Failed to get socket streams");
        }
        
        this.sendQueue = new BQueue<>(1000);
        Thread sender = new Thread(new Sender(this.sendQueue, this.dos));
        sender.start();
        this.requestQueue = requestQueue;
    }

    public void run() {
        // primeiro faz-se a autenticação/registo do cliente e só depois é que se instanciam
        // as threads de respostas e a de escrita
    
        Request r = null;
        boolean autenticado = false;
        while(!autenticado) {

            try {
                r = Request.deserialize(dis, this.sendQueue);
            }
            catch (IOException ioe) {
                System.out.println("Erro ao desserializar um request");
                return;
            }

            if(!(r.tipo == 1 || r.tipo == 2)) {
                try {
                    this.sendQueue.put(new Resposta(r.tipo, r.id, false, false, 0, 0, null, null));
                }
                catch (InterruptedException ie) {
                    System.out.println("Interrompido ao inserir resposta na queue");
                }
                continue;
            }
            
            // registo
            if(r.tipo == 1) {
                boolean existe = false;
                if(this.users.exists(r.s1)) {
                    existe = true;
                }
                else {
                    this.users.addUser(r.s1, r.s2);
                }
                try {
                    this.sendQueue.put(new Resposta(r.tipo, r.id, true, !existe, 0, 0, null, null));
                }
                catch (InterruptedException ie) {
                    System.out.println("Interrompido ao inserir na queue");
                }
            }
            // autenticação
            else {
                if(this.users.validaAcesso(r.s1, r.s2)) {
                    autenticado = true;
                }
                try {
                    this.sendQueue.put(new Resposta(r.tipo, r.id, true, autenticado, 0, 0, null, null));
                }
                catch (InterruptedException ie) {
                    System.out.println("Interrompido ao inserir na queue");
                }
            }
        }

        System.out.println("Utilizador " + r.s1 + " autenticado com sucesso");

        Request req = null;
        while(true) {

            try {
                req = Request.deserialize(this.dis, this.sendQueue);
            }
            catch (IOException ioe) {
                System.out.println("Failed to serialize");
                return;
            }

            try {
                this.requestQueue.put(req);
            }
            catch (InterruptedException ie) {
                System.out.println("Interrupted while inserting a request in the queue");
                return;
            }
        }
    }
}
