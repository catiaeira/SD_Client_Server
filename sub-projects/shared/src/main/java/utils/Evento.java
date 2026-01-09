package utils;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class Evento {
    public final String nomeProduto;
    public final int quantidade;
    public final double preco;

        public Evento(String nomeProduto, int quantidade, double preco) {
        this.nomeProduto = nomeProduto;
        this.quantidade = quantidade;
        this.preco = preco; // preço de 1 unidade; multiplicar por quantidade para obter o total
    }
    public static Evento deserializeEvento (DataInputStream in) throws IOException {
        String nomeProduto = in.readUTF();
        int quantidade = in.readInt();
        double preco = in.readDouble();
        return new Evento(nomeProduto, quantidade, preco);
    }
    public void serializeEvento (DataOutputStream out) throws IOException {
        out.writeUTF (this.nomeProduto);
        out.writeInt (this.quantidade);
        out.writeDouble(this.preco);
    }
    public int sizeOfEvento() {
        return Integer.BYTES + Double.BYTES + this.nomeProduto.getBytes().length;
    }
}
