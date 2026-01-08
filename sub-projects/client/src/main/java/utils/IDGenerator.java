package utils;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class IDGenerator {
    
    private int contador;
    private Lock l;

    public IDGenerator() {
        this.contador = 0;
        this.l = new ReentrantLock();
    }

    public int nextId() {
        this.l.lock();
        try {
            return this.contador++;
        }
        finally {
            this.l.unlock();
        }
    }
}
