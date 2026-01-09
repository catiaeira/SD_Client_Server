package utils;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Demultiplexer {
    
    private Map<Integer, BQueue<Resposta>> respostas;
    private Lock l;
    
    public Demultiplexer() {
        this.respostas = new HashMap<>();
        this.l = new ReentrantLock();
    }

    /**
     * Bloqueia até haver uma resposta disponível
     * 
     * @param id id do pedido
     *
     * @return resposta
     */
    public Resposta get(int id) {
        this.l.lock();

        BQueue<Resposta> q = null;
        try {
            q = this.respostas.get(id);
    
            if(q == null) {
                q = new BQueue<>(1);
                this.respostas.put(id, q);
            }
        }
        finally {
            this.l.unlock();
        }

        Resposta r = null;
        try {
            r = q.get();
        }
        catch (InterruptedException ie) {
            System.out.println("Interrupted while wating for response " + id);
        }

        this.l.lock();
        this.respostas.remove(id);
        this.l.unlock();

        return r;
    }

    public void put(Resposta r) {
        this.l.lock();
        
        BQueue<Resposta> q = null;
        try {
            q = this.respostas.get(r.id);
    
            if(q == null) {
                q = new BQueue<>(1);
                this.respostas.put(r.id, q);
            }
        }
        finally {
            this.l.unlock();
        }

        try {
            q.put(r);
        }
        catch (InterruptedException ie) {
            System.out.println("Interrupted while waiting to insert a response " + r.id);
        }
    }
}
