import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import utils.BQueue;
import utils.Demultiplexer;
import utils.Evento;
import utils.IDGenerator;
import utils.Mensagem;
import utils.Request;
import utils.Resposta;
import workers.ClientReceiver;
import workers.Sender;

public class ClienteFacade implements FacadeInterface {
    
    private Socket s;
    private DataInputStream dis;
    private DataOutputStream dos;
    private IDGenerator ids;
    private BQueue<Mensagem> sendQueue;
    private Demultiplexer demultiplexer;

    public ClienteFacade() {
        try {
            this.s = new Socket("localhost", 12345);
        }
        catch (UnknownHostException uhe) {
            System.out.println("Unknown host");
        }
        catch (IOException ioe) {
            System.out.println("Error initializing the socket");
        }

        try {
            this.dis = new DataInputStream(new BufferedInputStream(this.s.getInputStream()));
            this.dos = new DataOutputStream(new BufferedOutputStream(this.s.getOutputStream()));
        }
        catch (IOException ioe) {
            System.out.println("Failed to get socket streams");
        }

        this.ids = new IDGenerator();
        this.sendQueue = new BQueue<>(1000);
        Thread sender = new Thread(new Sender(this.sendQueue, this.dos));
        sender.start();
        this.demultiplexer = new Demultiplexer();
        Thread receiver = new Thread(new ClientReceiver(this.demultiplexer, this.dis));
        receiver.start();
    }

    public boolean registar(String userName, String password) {
        int id = this.ids.nextId();

        Request r = new Request(1, id, userName, password, 0, 0, null);

        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }

        // ler resposta
        Resposta ans = this.demultiplexer.get(id);

        return ans != null && ans.valid && ans.b;
    }

    public boolean autenticar(String userName, String password){
        int id = this.ids.nextId();

        Request r = new Request(2, id, userName, password, 0, 0, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        return ans != null && ans.valid && ans.b;
    }

    public void adicionarEvento(String nomeProduto, int quantidade, double preco){
        int id = this.ids.nextId();

        Request r = new Request(3, id, nomeProduto, null, quantidade, preco, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        if(ans != null && ans.valid) System.out.println("Evento adicionado com sucesso");
        else System.out.println("Não foi possível adicionar um evento");
    }

    public void comecarNovoDia(){
        int id = this.ids.nextId();

        Request r = new Request(4, id, null, null, 0, 0, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        if(ans != null && ans.valid) System.out.println("Dia avançado com sucesso");
        else System.out.println("Não foi possível avançar o dia");
    }

    public int agregacaoQuantidade(String nomeProduto, int dias) {
        int id = this.ids.nextId();

        Request r = new Request(5, id, nomeProduto, null, dias, 0, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        if(ans != null && ans.valid) return ans.i;
        else return -1;
    }

    public int agregacaoVolume(String nomeProduto, int dias){
        int id = this.ids.nextId();

        Request r = new Request(6, id, nomeProduto, null, dias, 0, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        if(ans != null && ans.valid) return ans.i;
        else return -1;
    }

    public double agregacaoPrecoMedio(String nomeProduto, int dias){
        int id = this.ids.nextId();

        Request r = new Request(7, id, nomeProduto, null, dias, 0, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        if(ans != null && ans.valid) return ans.d;
        else return -1;
    }

    public double agregacaoPrecoMaximo(String nomeProduto, int dias){
        int id = this.ids.nextId();

        Request r = new Request(8, id, nomeProduto, null, dias, 0, null);
        
        try {
            this.sendQueue.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Failed to insert in the send queue");
        }
        
        Resposta ans = this.demultiplexer.get(id);

        if(ans != null && ans.valid) return ans.d;
        else return -1;
    }

    public List<Evento> listaEventos(Set<String> nomesProdutos){return new ArrayList<Evento>();}

    public boolean venderDoisProdutos(String p1, String p2){return true;}

    public String nVendasSeguidas(int n){return "nada";}

}
