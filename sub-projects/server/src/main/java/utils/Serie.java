package utils;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

public class Serie { // placeholder
    public final int dia;
    public Set<Evento> eventos;

    public Serie (int dia, Set<Evento> eventos) {
        this.dia = dia;
        this.eventos = eventos;
    }

    public void serializeSerie (DataOutputStream out) throws IOException {
        out.writeInt(this.dia);
        out.writeInt (this.eventos.size());
        for (Evento evento : this.eventos) {
            evento.serializeEvento (out);
        }
    }

    public static Serie deserializeSerie (DataInputStream in) throws IOException {
        int dia = in.readInt();
        int eventosSize = in.readInt();

        Set<Evento> eventos = new HashSet<>(eventosSize);
        for (int i = 0; i < eventosSize; i++) {
            eventos.add (Evento.deserializeEvento(in));
        }
        return new Serie (dia, eventos);
    }
    public int getNumBytes () {
        int sizeOfEventos = 0;
        for (Evento evento : this.eventos) sizeOfEventos+= evento.sizeOfEvento();

        return Integer.BYTES*2 + sizeOfEventos; // dia, numero de eventos, e o tamanho dos eventos
    }
}
