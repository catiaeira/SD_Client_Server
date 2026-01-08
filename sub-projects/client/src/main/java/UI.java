import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UI {
    private FacadeInterface facade = new ClienteFacade();
    private UserInput input = new UserInput();

    public void run() {
                NewMenu mainMenu = new NewMenu(new String[]{
                "Criar Utilizador",
                "Login de Utilizador",
                "Login de Administrador"
        }, "Menu Principal");

        mainMenu.setHandler(1, this::criarUtilizador);
        mainMenu.setHandler(2, this::loginUtilizador);
        mainMenu.setHandler(3, this::loginAdmin);

        mainMenu.run();
    }

    public String obterUsername() {
        return input.lerString("Utilizador: ",
                "Nome de utilizador inválido!",
                i -> i != null && i.matches("^[a-zA-Z0-9._#$&\\-]+$") //permite todas as letras, dígitos, e os caracteres especiais indicados
        );
    }

    public String obterPassword() {
        return input.lerString("Password: ",
                "Password inválida!",
                i -> i != null && i.matches("^[a-zA-Z0-9._#$&\\-]+$") //permite todas as letras, dígitos, e os caracteres especiais indicados
        );
    }

    public void criarUtilizador() {
        if(facade.registar(obterUsername(), obterPassword())) System.out.println("Utilizador criado com sucesso!");
        else System.out.println("Criação de utilizador falhou!");
    }

    public void loginUtilizador() {
        String nome = obterUsername();

        if(!facade.autenticar(nome, obterPassword())) System.out.println("Nome e/ou password inválidos.");

        NewMenu menu = getUserMenu("Utilizador", nome);
        menu.run();
    }

    public void loginAdmin() {
        String nome = obterUsername();

        if(!facade.autenticar(nome, obterPassword())) System.out.println("Nome e/ou password inválidos.");

        NewMenu menu = getUserMenu("Administrador", nome);
        menu.run();
    }

    public NewMenu getUserMenu(String type, String name) {
        List<String> opcoes = new ArrayList<>();

        opcoes.add("Quantidade vendida de um produto em n dias");
        opcoes.add("Valor das vendas de um produto em n dias");
        opcoes.add("Preço médio de venda de um produto");
        opcoes.add("Preço máximo de um produto");
        opcoes.add("Ver transações de dado produto");
        opcoes.add("Vendas simultâneas");
        opcoes.add("Vendas consecutivas");

        if (type.equals("Administrador")) {
            opcoes.add("Começar novo dia");
        }

        String[] arrayOpcoes = opcoes.toArray(new String[0]);

        NewMenu menu = new NewMenu(arrayOpcoes, type + " " + name);

        menu.setHandler(1, this::agregacaoQuantidade);
        menu.setHandler(2, this::agregacaoVolume);
        menu.setHandler(3, this::agregacaoPrecoMedio);
        menu.setHandler(4, this::agregacaoPrecoMaximo);
        menu.setHandler(5, this::listaEventos);
        menu.setHandler(6, this::venderDoisProdutos);
        menu.setHandler(7, this::nVendasSeguidas);

        if (type.equals("Administrador")) {
            menu.setHandler(8, () -> facade.comecarNovoDia());
        }

        return menu;
    }

    private String obterNomeProduto() {
        return input.lerString("Produto: ",
                "Produto inválido!",
                i -> i != null && i.matches("^\\p{L}+$") //permite qualquer letra Unicode, incluindo diacríticos
        );
    }

    private int obterNumeroDias() {
        return input.lerInt("Nº de dias anteriores a consultar: ",
                "Deve inserir um número maior que 0.",
                i -> i>0);
    }

    //agregacaoQuantidade(String nomeProduto, int dias)
    private void agregacaoQuantidade() {
        int res = facade.agregacaoQuantidade(obterNomeProduto(), obterNumeroDias());

        //send to blocking queue ??
    }

    //agregacaoVolume(String nomeProduto, int dias)
    private void agregacaoVolume() {
        double res = facade.agregacaoVolume(obterNomeProduto(), obterNumeroDias());

        //send to blocking queue ??
    }

    //agregacaoPrecoMedio(String nomeProduto, int dias)
    private void agregacaoPrecoMedio() {
        double res = facade.agregacaoPrecoMedio(obterNomeProduto(), obterNumeroDias());

        //send to blocking queue ??
    }

    //agregacaoPrecoMaximo(String nomeProduto, int dias)
    private void agregacaoPrecoMaximo() {
        double res = facade.agregacaoPrecoMaximo(obterNomeProduto(), obterNumeroDias());

        //send to blocking queue ??
    }

    //listaEventos(Set<String> nomesProdutos)
    private void listaEventos() {
        System.out.println("Insira os nomes dos produtos que pretende consultar, separados por vírgulas (Ex.: p1, p2, p3)");
        String produtos = input.lerString("Produtos: ", "Input inválido!", s -> s != null && !s.isEmpty());

        Set<String> produtosSet = new HashSet<>();
        for (String s : produtos.split(",")) {
            produtosSet.add(s.trim());
        }

        List<Evento> res = facade.listaEventos(produtosSet);
        System.out.println("Eventos encontrados:");             //send to blocking queue ??
        for (Evento e : res) {
            System.out.println(e);
        }
    }

    //venderDoisProdutos(String p1, String p2)
    private void venderDoisProdutos() {
        String p1 = obterNomeProduto();
        String p2 = obterNomeProduto();
        if(facade.venderDoisProdutos(p1, p2)) System.out.println(p1 + " e " + p2 + " vendidos simultaneamente.");
        else System.out.println(p1 + " e " + p2 + " não foram vendidos simultaneamente hoje.");
    }

    //nVendasSeguidas(int n)
    private void nVendasSeguidas() {
        int n = input.lerInt("Nº de vendas consecutivas a considerar: ", "Deve inserir um número superior a 1", i -> i>1);
        String res = facade.nVendasSeguidas(n);
        System.out.println("O primeiro produto a efetuar " + n + " vendas consecutivas foi: " + res); //send to blocking queue ??
    }
}