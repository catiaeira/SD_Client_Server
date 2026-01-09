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

    public boolean autenticar(String userName, String password){return true;}

    public void adicionarEvento(String nomeProduto, int quantidade, double preco){}

    public void comecarNovoDia(){}

    public int agregacaoQuantidade(String nomeProduto, int dias) {
        try {
            Thread.sleep(7000);
        }
        catch (InterruptedException ie) {
            ie.printStackTrace();
        }
        return 7;
    }

    public double agregacaoVolume(String nomeProduto, int dias){return 10;}

    public double agregacaoPrecoMedio(String nomeProduto, int dias){return 5;}

    public double agregacaoPrecoMaximo(String nomeProduto, int dias){return 12;}

    public List<Evento> listaEventos(Set<String> nomesProdutos){return new ArrayList<Evento>();}

    public boolean venderDoisProdutos(String p1, String p2){return true;}

    public String nVendasSeguidas(int n){return "yippee";}

}
