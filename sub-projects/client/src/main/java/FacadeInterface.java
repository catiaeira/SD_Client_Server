import utils.Evento;

import java.util.List;
import java.util.Set;

public interface FacadeInterface {

    /**
     * Registar cliente
     * 
     * @param userName Nome a registar
     * @param password 
     *
     * @return true se foi possível registar, false caso contrário (e.g., userName já usado ou inválido)
     */
    public boolean registar(String userName, String password);

    /**
     * 
     * 
     * @param userName 
     * @param password
     *
     * @return false se o userName não existe ou password incorreta
     */
    public boolean autenticar(String userName, String password); 

    public void adicionarEvento(String nomeProduto, int quantidade, double preco);

    /**
     * Exclusivo para o utilizador admin
     */
    public void comecarNovoDia();

    /**
     * Devolve a quantidade de unidades de um produto p vendidas nos últimos d
     * dias anteriores.
     * @param nomeProduto
     * @param dias
     * 
     * @return quantidade de vendas
     */
    public int agregacaoQuantidade(String nomeProduto, int dias);

    /**
     * Devolve o valor total das vendas de um produto p nos últimos d dias anteriores.
     * 
     * @param nomeProduto
     * @param dias
     *
     * @return volume de vendas
     */
    public double agregacaoVolume(String nomeProduto, int dias);

    /**
     * Devolve o preço médio de venda de um produto p nos últimos d dias anteriores.
     * 
     * @param nomeProduto
     * @param dias
     * 
     * @return preço médio de venda
     */
    public double agregacaoPrecoMedio(String nomeProduto, int dias);

    /**
     * Devolve o preço máximo de venda de um produto p nos últimos d dias anteriores.
     * 
     * @param nomeProduto
     * @param dias
     * 
     * @return preço máximo de venda
     */
    public double agregacaoPrecoMaximo(String nomeProduto, int dias);

    /**
     * Devolve a lista de eventos relativa aos produtos pertencentes a um conjunto c, do dia anterior d.
     * 
     * @param nomesProdutos
     * 
     * @return lista de eventos
     */
    public List<Evento> listaEventos(Set<String> nomesProdutos);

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
    public boolean venderDoisProdutos(String p1, String p2);

    /**
     * Vendas consecutivas. Reportar assim que tenham sido efetuadas n vendas consecutivas de um
     * mesmo produto no dia corrente, devolvendo o nome do produto. A operação deve ficar bloqueada
     * até tal acontecer, ou até o dia terminar, devolvendo null nesse caso.
     * 
     * @param n
     *
     * @return nome do produto vendido n vezes ou null se passou o dia sem atingir o limite
     */
    public String nVendasSeguidas(int n);
}

