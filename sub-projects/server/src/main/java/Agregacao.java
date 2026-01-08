import java.util.Set;

public class Agregacao { // placeholder...
    public final int dia;
    public final String nomeProduto;
    public final int quantidade;
    public final double preco;
    public final int tipo;

    public Agregacao(int dia) { // agregação de um só dia
        this.dia = dia;

    }
    public Agregacao (Set<Agregacao> agregacoes) { // agregação a partir de outras (junta os dados)

    }
}
