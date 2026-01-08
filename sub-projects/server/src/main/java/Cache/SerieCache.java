package Cache;

import utils.Serie;

import java.io.*;
import java.util.*;
import java.util.concurrent.locks.*;

/**
 * Guarda as séries em memória por dia
 */
public class SerieCache {
    private HashMap<Integer, SerieEntry> map = new HashMap<>();
    private int currDia;
    private Deque<Integer> LRUList = new LinkedList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final int MAX_DIAS;

    public SerieCache(int maxDias) {
        this.MAX_DIAS = maxDias;
    }
    public void setCurrDia(int currDia) {
        this.currDia = currDia;
    }

    /**
     * Classe que guarda e gere uma série.
     */
    public static class SerieEntry {
        final Serie serie;
        private final ReentrantLock lock = new ReentrantLock();
        private int threadsAUsar = 0;

        SerieEntry(Serie serie) {
            this.serie = serie;
        }

        void incrementThreads() {
            lock.lock();
            try {
                threadsAUsar++;
            } finally {
                lock.unlock();
            }
        }

        void decrementThreads() {
            lock.lock();
            try {
                if (threadsAUsar > 0) {
                    threadsAUsar--;
                }
            } finally {
                lock.unlock();
            }
        }

        int getThreadsAUsar() {
            lock.lock();
            try {
                return threadsAUsar;
            } finally {
                lock.unlock();
            }
        }
    }

    /**
     * Devolve a série de um determinado dia.
     * Se estiver em cache, pôr na cabeça da lista LRU.
     * Se não, buscar ao disco. Caso a cache esteja cheia, expulsar a última da lista LRU
     * @param dia O dia pretendido
     * @return A série do dia pretendido,
     */
    public SerieEntry get(int dia) {
        SerieEntry serie;
        try{
            lock.readLock().lock();
            serie = map.get(dia);
            if (serie != null) {
                LRUList.remove(dia);
                LRUList.addFirst(dia); // colocar na cabeça
                serie.incrementThreads();
                return serie;
            }
        } finally {
            lock.readLock().unlock();
        }

        // serie não presente na cache
        Serie serieFromDisk = getFromDisk(dia);
        serie = new SerieEntry(serieFromDisk);

        boolean free = removeAvailableLRUfromCache ();
        if (!free) {
           return serie;
        }
            // adiciona à cache
        try {
            lock.writeLock().lock();

            serie.incrementThreads();
            map.put(dia, serie);
            LRUList.addFirst(dia);
            return serie;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Decrementa o contador de threads que estão a usar esta entry
     */
    public void stopUsingEntry(SerieEntry serie) {
        if (serie != null) {
            serie.decrementThreads();
        }
    }

    public boolean removeAvailableLRUfromCache () {
        try {
            lock.writeLock().lock();
            if (map.size() >= MAX_DIAS) {                       // cache cheia, temos que retirar uma entry
                Iterator<Integer> iterator = LRUList.descendingIterator();
                while (iterator.hasNext()) {
                    int diaCandidate = iterator.next();
                    SerieEntry candidate = map.get(diaCandidate);

                    if (candidate != null &&
                            candidate.getThreadsAUsar() == 0 && // encontramos uma entry que ninguém está a usar
                            diaCandidate != currDia) {          // e não é o próprio dia, logo podemos remover

                        map.remove(diaCandidate);
                        iterator.remove();
                        return true;
                    }
                }
                // todas as series estão em uso
                return false;
            }
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Lê do disco e obtém a série do dia
     * @param dia O dia pretendido
     * @return A série do dia pretendido
     */
    public Serie getFromDisk(int dia) {
        final String FILEPATH = "series.txt";

        File file = new File(FILEPATH);
        if (!file.exists()) {
            return null;
        }
        try (DataInputStream dis = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            while (true) {
                Serie s = Serie.deserializeSerie(dis);
                if (s.dia == dia) {
                    return s;
                }
            }
        } catch (EOFException e) {
            return null;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    public void writeToDisk (Serie serie) {
        final String FILEPATH = "series.txt";
        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(FILEPATH, true)))) {
            serie.serializeSerie(dos);
        } catch  (Exception e) {
            e.printStackTrace();
        }
    }
}
