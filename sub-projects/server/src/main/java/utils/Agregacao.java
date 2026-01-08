package utils;

import java.util.Set;

public class Agregacao { // placeholder...
    public final int dia;
    public final String nomeProduto;
    public final int quantidade;
    public final double preco;
    public final int tipo;

    public Agregacao(int dia, String nomeProduto) { // agregação de um só dia
        this.dia = dia;
        this.nomeProduto = nomeProduto;
        this.quantidade = 0;
        this.preco = 0.0;
        this.tipo = 0;
    }
    public Agregacao (Set<Agregacao> agregacoes) { // agregação a partir de outras (junta os dados)
        this.dia = 0;
        this.nomeProduto = "";
        this.quantidade = 0;
        this.preco = 0.0;
        this.tipo = 0;
    }
}
