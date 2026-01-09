package utils;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

public class Request implements Mensagem {
    public final int tipo;
    public final int id;
    public final String s1;
    public final String s2;
    public final int i;
    public final double d;
    public final Set<String> produtos;
    public final BQueue<Mensagem> sendQueue;

    // usado para o cliente
    public Request(int tipo, int id, String s1, String s2, int i, double d, Set<String> produtos) {
        this.tipo = tipo;
        this.id = id;
        this.s1 = s1;
        this.s2 = s2;
        this.i = i;
        this.d = d;
        this.produtos = produtos;
        this.sendQueue = null;
    }

    // usado para o servidor
    public Request(int tipo, int id, String s1, String s2, int i, double d, Set<String> produtos, BQueue<Mensagem> sendQueue) {
        this.tipo = tipo;
        this.id = id;
        this.s1 = s1;
        this.s2 = s2;
        this.i = i;
        this.d = d;
        this.produtos = produtos;
        this.sendQueue = sendQueue;
    }

    /**
     * Serializa um request de acordo com o seu tipo (faz flush no final)
     *
     * @param dos stream para escrever o request 
     * 
     * @throws IOException se houver erro ao escrever para a stream
     */
    public void serialize(DataOutputStream dos) throws IOException {
        dos.writeInt(this.tipo);
        dos.writeInt(this.id);
        
        switch (this.tipo) {
            case 1:
                dos.writeUTF(this.s1);
                dos.writeUTF(this.s2);
                break;

            case 2:
                dos.writeUTF(this.s1);
                dos.writeUTF(this.s2);
                break;
        
            case 3:
                dos.writeUTF(this.s1);
                dos.writeInt(this.i);
                dos.writeDouble(this.d);
                break;

            case 4:
                // começar novo dia não leva argumentos
                break;

            case 5:
                dos.writeUTF(this.s1);
                dos.writeInt(this.i);
                break;

            case 6:
                dos.writeUTF(this.s1);
                dos.writeInt(this.i);
                break;
        
            case 7:
                dos.writeUTF(this.s1);
                dos.writeInt(this.i);
                break;

            case 8:
                dos.writeUTF(this.s1);
                dos.writeInt(this.i);
                break;
            
            case 9:
                dos.writeInt(this.produtos.size());
                for(String produto: this.produtos) {
                    dos.writeUTF(produto);
                }
                break;

            case 10:
                dos.writeUTF(this.s1);
                dos.writeUTF(this.s2);
                break;
        
            case 11:
                dos.writeInt(this.i);
                break;

            default:
                System.out.println("Tipo desconhecido de request detetado");
                break;
        }

        dos.flush();
    }

    /**
     * Produz um request a partir da input stream
     * 
     * @param dis
     * 
     * @return objeto Request
     * 
     * @throws IOException
     */
    public static Request deserialize(DataInputStream dis, BQueue<Mensagem> sendQueue) throws IOException {
        int tipo = dis.readInt();
        int id = dis.readInt();
        
        Request r = null;
        String s1 = null;
        String s2 = null;
        int i = -1;
        double d = -1;

        switch (tipo) {
            case 1:
                s1 = dis.readUTF();
                s2 = dis.readUTF();
                r = new Request(tipo, id, s1, s2, -1, -1, null, sendQueue);
                break;

            case 2:
                s1 = dis.readUTF();
                s2 = dis.readUTF();
                r = new Request(tipo, id, s1, s2, -1, -1, null, sendQueue);
                break;
        
            case 3:
                s1 = dis.readUTF();
                i = dis.readInt();
                d = dis.readDouble();
                r = new Request(tipo, id, s1, null, i, d, null, sendQueue);
                break;

            case 4:
                // começar novo dia não leva argumentos
                r = new Request(tipo, id, null, null, -1, -1, null, sendQueue);
                break;

            case 5:
                s1 = dis.readUTF();
                i = dis.readInt();
                r = new Request(tipo, id, s1, null, i, -1, null, sendQueue);
                break;

            case 6:
                s1 = dis.readUTF();
                i = dis.readInt();
                r = new Request(tipo, id, s1, null, i, -1, null, sendQueue);
                break;
        
            case 7:
                s1 = dis.readUTF();
                i = dis.readInt();
                r = new Request(tipo, id, s1, null, i, -1, null, sendQueue);
                break;

            case 8:
                s1 = dis.readUTF();
                i = dis.readInt();
                r = new Request(tipo, id, s1, null, i, -1, null, sendQueue);
                break;
            
            case 9:
                int size = dis.readInt();
                Set<String> set = new HashSet<>(size);
                for(int j = 0; j < size; j++) {
                    set.add(dis.readUTF());
                }
                r = new Request(tipo, id, null, null, -1, -1, set, sendQueue);
                break;

            case 10:
                s1 = dis.readUTF();
                s2 = dis.readUTF();
                r = new Request(tipo, id, s1, s2, -1, -1, null, sendQueue);
                break;
        
            case 11:
                i = dis.readInt();
                r = new Request(tipo, id, null, null, i, -1, null, sendQueue);
                break;

            default:
                System.out.println("Tipo desconhecido de request detetado");
                throw new IOException();
        }

        return r;
    }
}
