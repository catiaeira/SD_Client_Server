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
    private BQueue<Mensagem> receiveQueue;

    public LoginRegistoHandler(Socket socket, int workers, UserManager users) {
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
        this.receiveQueue = new BQueue<>(1000);
    }

    public void run() {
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
                this.sendQueue.put(new Resposta(r.tipo, r.id, false, false, 0, 0, null, null));
            }
            catch (InterruptedException ie) {
                System.out.println("Interrompido ao inserir resposta na queue");
            }
            return;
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
        boolean autenticado = false;
        if(r.tipo == 2) {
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

        if(autenticado) {
            System.out.println("Utilizador " + r.s1 + " autenticado");
        }

        // É PRECISO TER UMA BQ PARA OS WORKERS LEREM OS PEDIDOS E UMA BQ PARA OS WORKERS ESCREVEREM AS RESPOSTAS
        // ESTA LOGINREGISTOHANDLER VAI PROCESSAR O LOGIN DO GAJO E FICAR À ESCUTA DE PEDIDOS
        // PROVAVELMENTE TER OUTRA THREAD A TRATAR DAS ESCRITAS
    }
}
