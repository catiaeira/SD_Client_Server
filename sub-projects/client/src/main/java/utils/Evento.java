package utils;

public class Evento {
    public final String nomeProduto;
    public final int quantidade;
    public final double preco;

    public Evento(String nomeProduto, int quantidade, double preco) {
        this.nomeProduto = nomeProduto;
        this.quantidade = quantidade;
        this.preco = preco; // preço de 1 unidade; multiplicar por quantidade para obter o total
    }
}
