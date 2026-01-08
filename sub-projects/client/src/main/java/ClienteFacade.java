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

import utils.Evento;
import utils.Request;

public class ClienteFacade implements FacadeInterface {
    // construtor instancia o socket e as DataStreams

    // cada método vai enviar os argumentos para o socket 

    // fazer a deserialização da lista não será trivial, tem que se discutir depois

    private Socket s;
    private DataInputStream dis;
    private DataOutputStream dos;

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
    }

    public boolean registar(String userName, String password) {
        Request r = new Request(1, 0, userName, password, 0, 0, null);
        try {
            r.serialize(this.dos);
        }
        catch (IOException ioe) {
            System.out.println("Failed to serialize request");
        }

        // ler resposta
        boolean registo = false;

        try {
            int id = this.dis.readInt();
            boolean haResposta = this.dis.readBoolean();
            if(haResposta) {
                registo = this.dis.readBoolean();
                if(registo) {
                    System.out.println("Sucesso");
                }
                else {
                    System.out.println("Insucesso");
                }
            }

        }
        catch (IOException ioe) {
            System.out.println("Failed to read answers from socket stream");
        }

        return registo;
    }

    /**
     *
     *
     * @param userName
     * @param password
     *
     * @return false se o userName não existe ou password incorreta
     */
    public boolean autenticar(String userName, String password){return true;}

    public void adicionarEvento(String nomeProduto, int quantidade, double preco){}

    /**
     * Exclusivo para o utilizador admin
     */
    public void comecarNovoDia(){}

    /**
     * Devolve a quantidade de unidades de um produto p vendidas nos últimos d
     * dias anteriores.
     * @param nomeProduto
     * @param dias
     *
     * @return quantidade de vendas
     */
    public int agregacaoQuantidade(String nomeProduto, int dias) {
        try {
            Thread.sleep(7000);
        }
        catch (InterruptedException ie) {
            ie.printStackTrace();
        }
    return 7;}

    /**
     * Devolve o valor total das vendas de um produto p nos últimos d dias anteriores.
     *
     * @param nomeProduto
     * @param dias
     *
     * @return volume de vendas
     */
    public double agregacaoVolume(String nomeProduto, int dias){return 10;}

    /**
     * Devolve o preço médio de venda de um produto p nos últimos d dias anteriores.
     *
     * @param nomeProduto
     * @param dias
     *
     * @return preço médio de venda
     */
    public double agregacaoPrecoMedio(String nomeProduto, int dias){return 5;}

    /**
     * Devolve o preço máximo de venda de um produto p nos últimos d dias anteriores.
     *
     * @param nomeProduto
     * @param dias
     *
     * @return preço máximo de venda
     */
    public double agregacaoPrecoMaximo(String nomeProduto, int dias){return 12;}

    /**
     * Devolve a lista de eventos relativa aos produtos pertencentes a um conjunto c, do dia anterior d.
     *
     * @param nomesProdutos
     *
     * @return lista de eventos
     */
    public List<Evento> listaEventos(Set<String> nomesProdutos){return new ArrayList<Evento>();}

    /**
     * Vendas simultâneas. Reportar mal tenham sido vendidos dois produtos específicos, p1 e p2 , no dia
     * corrente, devolvendo true nesse caso. A operação deve ficar bloqueada até tal acontecer, ou até o
     * dia terminar, devolvendo false nesse caso.
     *
     * @param p1
     * @param p2
     *
     * @return true se foram vendidos, false se passou o dia sem vender os dois
     */
    public boolean venderDoisProdutos(String p1, String p2){return true;}

    /**
     * Vendas consecutivas. Reportar assim que tenham sido efetuadas n vendas consecutivas de um
     * mesmo produto no dia corrente, devolvendo o nome do produto. A operação deve ficar bloqueada
     * até tal acontecer, ou até o dia terminar, devolvendo null nesse caso.
     *
     * @param n
     *
     * @return nome do produto vendido n vezes ou null se passou o dia sem atingir o limite
     */
    public String nVendasSeguidas(int n){return "yippee";}

}
