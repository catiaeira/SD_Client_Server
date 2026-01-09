package utils;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

public class Resposta implements Mensagem{
    
    // o id e o tipo são mesmos dos requests;
    // a resposta é interpretada dependendo do request que foi feito
    public final int tipo; 
    public final int id;
    public final boolean valid;
    public final boolean b;
    public final int i;
    public final double d;
    public final List<Evento> l;
    public final String s;

    public Resposta(int tipo, int id, boolean valid, boolean b, int i, double d, List<Evento> l, String s) {
        this.tipo = tipo;
        this.id = id;
        this.valid = valid;
        this.b = b;
        this.i = i;
        this.d = d;
        this.l = l;
        this.s = s;
    }

    public void serialize(DataOutputStream dos) throws IOException {
        dos.writeInt(this.tipo);
        dos.writeInt(this.id);
        dos.writeBoolean(this.valid);

        if(!this.valid) {
            return;
        }

        switch (this.tipo) {
            case 1:
                dos.writeBoolean(this.b);
                break;

            case 2:
                dos.writeBoolean(this.b);
                break;
        
            case 3:
                // adicionar novo evento não devolve nada
                break;

            case 4:
                // começar novo dia não devolve nada
                break;

            case 5:
                dos.writeInt(this.i);
                break;

            case 6:
                dos.writeDouble(this.d);
                break;
        
            case 7:
                dos.writeDouble(this.d);
                break;

            case 8:
                dos.writeDouble(this.d);
                break;
            
            case 9:
                // TODO: falta a serialização de Evento que vem da branch da cache e fazer a serialização em condições da lista
                break;

            case 10:
                dos.writeBoolean(this.b);
                break;
        
            case 11:
                dos.writeUTF(this.s);
                break;

            default:
                System.out.println("Tipo desconhecido de request detetado");
                break;
        }

        dos.flush();
    }

    public static Resposta deserialize(DataInputStream dis) throws IOException {
        int tipo = dis.readInt();
        int id = dis.readInt();
        boolean valid = dis.readBoolean();

        Resposta r = null;
        int i = 0;
        double d = 0;
        boolean b = false;
        String s = null;

        if(!valid) {
            return null;
        }

        switch (tipo) {
            case 1:
                b = dis.readBoolean();
                r = new Resposta(tipo, id, valid, b, 0, 0, null, null);
                break;

            case 2:
                b = dis.readBoolean();
                r = new Resposta(tipo, id, valid, b, 0, 0, null, null);
                break;
        
            case 3:
                // adicionar novo evento não devolve nada
                r = new Resposta(tipo, id, valid, false, 0, 0, null, null);
                break;

            case 4:
                // começar novo dia não devolve nada
                r = new Resposta(tipo, id, valid, false, 0, 0, null, null);
                break;

            case 5:
                i = dis.readInt();
                r = new Resposta(tipo, id, valid, false, i, 0, null, null);
                break;

            case 6:
                d = dis.readDouble();
                r = new Resposta(tipo, id, valid, false, 0, d, null, null);
                break;
        
            case 7:
                d = dis.readDouble();
                r = new Resposta(tipo, id, valid, false, 0, d, null, null);
                break;

            case 8:
                d = dis.readDouble();
                r = new Resposta(tipo, id, valid, false, 0, d, null, null);
                break;
            
            case 9:
                // TODO: falta a serialização de Evento que vem da branch da cache e fazer a serialização em condições da lista
                break;

            case 10:
                b = dis.readBoolean();
                r = new Resposta(tipo, id, valid, b, 0, 0, null, null);
                break;
        
            case 11:
                s = dis.readUTF();
                r = new Resposta(tipo, id, valid, false, 0, 0, null, s);
                break;

            default:
                System.out.println("Tipo desconhecido de request detetado");
                r = new Resposta(tipo, id, false, false, 0, 0, null, null);
                break;
        }

        return r;
    }
}
