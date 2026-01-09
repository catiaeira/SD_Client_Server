import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import utils.BQueue;
import utils.Evento;

public class UI {
    private final FacadeInterface facade = new ClienteFacade();
    private final UserInput input = new UserInput();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final BQueue<String> bqueue = new BQueue<String>(10);
    private ReentrantLock aEscrever = new ReentrantLock();

    public void run() {
        startPrinter();

        NewMenu mainMenu = new NewMenu(new String[]{
                "Criar Utilizador",
                "Login de Utilizador",
                "Login de Administrador"
        }, "Menu Principal");

        mainMenu.setHandler(1, this::criarUtilizador);
        mainMenu.setHandler(2, this::loginUtilizador);
        mainMenu.setHandler(3, this::loginAdmin);

        mainMenu.run();
        shutdown();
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

        if(!facade.autenticar(nome, obterPassword())) {
            System.out.println("Nome e/ou password inválidos.");
            return;
        }

        NewMenu menu = getUserMenu("Utilizador", nome);
        menu.run();
    }

    public void loginAdmin() {
        String nome = obterUsername();

        if(!facade.autenticar(nome, obterPassword())) {
            System.out.println("Nome e/ou password inválidos.");
            return;
        }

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
        opcoes.add("Adicionar evento");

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
        menu.setHandler(8, this::adicionarEvento);

        if (type.equals("Administrador")) {
            menu.setHandler(9, facade::comecarNovoDia);
        }

        return menu;
    }

    private String obterNomeProduto() {
        return input.lerString("Produto: ",
                "Produto inválido!",
                i -> i != null && i.matches("^[\\p{L}\\d]+$") //permite qualquer letra Unicode, incluindo diacríticos
        );
    }

    private int obterNumeroDias() {
        return input.lerInt("Nº de dias anteriores a consultar: ",
                "Deve inserir um número maior que 0.",
                i -> i>0);
    }

    // agregacaoQuantidade(String nomeProduto, int dias)
    private void agregacaoQuantidade() {
        String produto;
        int dias;

        aEscrever.lock();
        try {
            produto = obterNomeProduto();
            dias = obterNumeroDias();
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            int res = facade.agregacaoQuantidade(produto, dias);

            try {
                bqueue.put("[ Foram vendidas " + res + " unidades de " + produto + " nos últimos " + dias + " dias. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //agregacaoVolume(String nomeProduto, int dias)
    private void agregacaoVolume() {
        String produto;
        int dias;

        aEscrever.lock();
        try {
            produto = obterNomeProduto();
            dias = obterNumeroDias();
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            double res = facade.agregacaoVolume(produto, dias);

            try {
                bqueue.put("[ A venda de " + produto + " rendeu " + res + " nos últimos " + dias + " dias. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //agregacaoPrecoMedio(String nomeProduto, int dias)
    private void agregacaoPrecoMedio() {
        String produto;
        int dias;

        aEscrever.lock();
        try {
            produto = obterNomeProduto();
            dias = obterNumeroDias();
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            double res = facade.agregacaoPrecoMedio(produto, dias);

            try {
                bqueue.put("[ O preço médio de " + produto + " foi " + res + " nos últimos " + dias + " dias. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //agregacaoPrecoMaximo(String nomeProduto, int dias)
    private void agregacaoPrecoMaximo() {
        String produto;
        int dias;

        aEscrever.lock();
        try {
            produto = obterNomeProduto();
            dias = obterNumeroDias();
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            double res = facade.agregacaoPrecoMaximo(produto, dias);

            try {
                bqueue.put("[ O preço máximo de " + produto + " foi " + res + " nos últimos " + dias + " dias. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //listaEventos(Set<String> nomesProdutos)
    private void listaEventos() {
        String produtos;

        aEscrever.lock();
        try {
            System.out.println("Insira os nomes dos produtos que pretende consultar, separados por vírgulas (Ex.: p1, p2, p3)");
            produtos = input.lerString("Produtos: ", "Input inválido!", s -> s != null && !s.isEmpty());
        } finally {
            aEscrever.unlock();
        }

        Set<String> produtosSet = new HashSet<>();
        for (String s : produtos.split(",")) {
            produtosSet.add(s.trim());
        }

        executor.submit(() -> {
            List<Evento> res = facade.listaEventos(produtosSet);
            StringBuilder resFormatado = new StringBuilder();

            try {
                resFormatado.append("[ Encontrados ").append(res.size()).append(" eventos ]");

                for (Evento e : res) {
                    resFormatado.append("\n").append(e);
                }

                bqueue.put(resFormatado.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //venderDoisProdutos(String p1, String p2)
    private void venderDoisProdutos() {
        String p1;
        String p2;

        aEscrever.lock();
        try {
            p1 = obterNomeProduto();
            p2 = obterNomeProduto();
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            boolean b = facade.venderDoisProdutos(p1, p2);

            try {
                if (b) bqueue.put("[ " + p1 + " e " + p2 + " vendidos simultaneamente. ]");
                else bqueue.put("[ " + p1 + " e " + p2 + " não foram vendidos simultaneamente hoje. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //nVendasSeguidas(int n)
    private void nVendasSeguidas() {
        int n;

        aEscrever.lock();
        try {
            n = input.lerInt("Nº de vendas consecutivas a considerar: ", "Deve inserir um número superior a 1", i -> i>1);
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            String res = facade.nVendasSeguidas(n);

            try {
                if(res!=null) bqueue.put("[ O primeiro produto a efetuar " + n + " vendas consecutivas foi: " + res + " ]");
                else bqueue.put("[ Nenhum produto efetuou " + n + " vendas consecutivas hoje. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    //adicionarEvento(String nomeProduto, int quantidade, double preco)
    private void adicionarEvento() {
        String produto;
        int quantidade;
        double preco;

        aEscrever.lock();
        try {
            produto = obterNomeProduto();
            quantidade = input.lerInt("Quantidade vendida: ",
                    "Deve inserir um número maior que 0.",
                    i -> i>0);
            preco = input.lerDouble("Preço da unidade: ",
                    "Deve inserir um valor maior que 0.",
                    i -> i>0);
        } finally {
            aEscrever.unlock();
        }

        executor.submit(() -> {
            facade.adicionarEvento(produto, quantidade, preco);

            try {
                bqueue.put("[ Evento adicionado: Venda de " + quantidade + " unidades de " + produto + " a " + preco + " cada unidade. ]");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private void startPrinter() {
        new Thread(() -> {
            try {
                while (true) {
                    String msg = bqueue.get();

                    if (msg.equals("encerrar")) {
                        System.out.println("Programa a encerrar.");
                        break;
                    }

                    aEscrever.lock();
                    try {
                        System.out.println("\n" +msg);
                    } finally {
                        aEscrever.unlock();
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    private void shutdown() {
        executor.shutdown();

        try {
            bqueue.put("O programa irá encerrar assim que possível.");

            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow(); // força o shutdown caso ainda haja threads ativas passados 30 segundos
            }

            bqueue.put("encerrar");
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}