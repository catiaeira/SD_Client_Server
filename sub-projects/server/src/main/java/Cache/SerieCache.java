package Cache;

import utils.Evento;
import utils.Serie;

import java.io.*;
import java.util.*;
import java.util.concurrent.locks.*;

/**
 * Guarda as séries em memória por dia
 */
public class SerieCache {
    private HashMap<Integer, SerieEntry> map = new HashMap<>();
    private int currDia = 1;
    private Deque<Integer> LRUList = new LinkedList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    private final Map<Integer, Long> index = new HashMap<>();     // dia -> posição no ficheiro em bytes
    private final ReentrantReadWriteLock indexLock = new ReentrantReadWriteLock();
    public static final String FILEPATH = "series.dat";

    private final int MAX_DIAS;

    public SerieCache(int maxDias) {
        this.MAX_DIAS = maxDias;
        loadToIndex();
    }
    public void incrementDay() {
        this.currDia++;
    }
    public int currDia() {
        return this.currDia;
    }

    /**
     * Classe que guarda e gere uma série.
     */
    public static class SerieEntry {
        private final Serie serie;
        public final ReentrantLock lock = new ReentrantLock();
        private int threadsAUsar = 0;

        public SerieEntry(Serie serie) {
            this.serie = serie;
        }

        public Serie getSerie() {
            return this.serie;
        }
        public void incrementThreads() {
            lock.lock();
            try {
                threadsAUsar++;
            } finally {
                lock.unlock();
            }
        }

        public void decrementThreads() {
            lock.lock();
            try {
                if (threadsAUsar > 0) {
                    threadsAUsar--;
                }
            } finally {
                lock.unlock();
            }
        }

        public int getThreadsAUsar() {
            lock.lock();
            try {
                return threadsAUsar;
            } finally {
                lock.unlock();
            }
        }
    }

    public void addEvento(Evento evento) {
        lock.writeLock().lock();
        try {
            SerieEntry s = map.get(currDia);
            if (s == null) {
                Serie novaSerie = new Serie(currDia, new HashSet<>());
                s = new SerieEntry(novaSerie);
                map.put(currDia, s);
            }

            s.lock.lock();
            try {
                s.getSerie().eventos.add(evento);
                LRUList.remove(currDia);
                LRUList.addFirst(currDia);
            } finally {
                s.lock.unlock();
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
    /**
     * Adicionar uma série a ser guardada.
     * @param serie A série a ser adicionada
     */
    public void add(Serie serie) {
        if (serie == null) return;
        int dia = serie.dia;
        lock.writeLock().lock();
        try {
            if (map.containsKey(dia)) {
                LRUList.remove(dia); // colocar na cabeça
                LRUList.addFirst(dia);
            }

            if (map.size() >= MAX_DIAS) {
                boolean removido = removeAvailableLRUfromCache();
                if (!removido) {
                    writeToDisk(serie); // se não conseguir espaço, vai para disco
                    return;
                }
            }

            SerieEntry entry = new SerieEntry(serie);
            map.put(serie.dia, entry);

            LRUList.addFirst(serie.dia);

        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Devolve a série de um determinado dia.
     * Se estiver em cache, pôr na cabeça da lista LRU.
     * Se não, buscar ao disco. Caso a cache esteja cheia, expulsar a última da lista LRU
     * @param dia O dia pretendido
     * @return A série do dia pretendido, é preciso chamar @stopUsingEntry após uso.
     */
    public SerieEntry get(int dia) {
        SerieEntry serie;
        lock.readLock().lock();
        try {
            serie = map.get(dia);
            if (serie != null) {
                serie.incrementThreads();
            }
        } finally {
            lock.readLock().unlock();
        }
        // se a série está na cache, atualizar LRU
        if (serie != null) {
            lock.writeLock().lock();
            try {
                LRUList.remove(dia); // colocar na cabeça
                LRUList.addFirst(dia);
            } finally {
                lock.writeLock().unlock();
            }
            return serie;
        }
        // serie não presente na cache
        Serie serieFromDisk = getFromDisk(dia);
        if (serieFromDisk == null) return null;

        SerieEntry novaSerie = new SerieEntry(serieFromDisk);

        boolean free = removeAvailableLRUfromCache();
        if (!free) {                                    // se não tem espaço na cache, não adiciona
            novaSerie.incrementThreads();
            return novaSerie;
        }
        // adicionar à cache
        try {
            lock.writeLock().lock();
            serie = map.get(dia);
            if (serie != null) {                        // verificar se outra thread já adicionou
                serie.incrementThreads();
                return serie;
            }
            novaSerie.incrementThreads();              //  senão, adicionamos nós
            map.put(dia, novaSerie);
            LRUList.addFirst(dia);
            return novaSerie;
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
                        Serie candidateSerie = candidate.getSerie();
                        map.remove(diaCandidate);
                        writeToDisk (candidateSerie);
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
        indexLock.readLock().lock();
        Long posicao;
        try {
            posicao = index.get(dia);
            if (posicao == null) {
                return null;
            }
        } finally {
            indexLock.readLock().unlock();
        }

        try (RandomAccessFile raf = new RandomAccessFile(FILEPATH, "r")) {
            raf.seek(posicao);
            DataInputStream dis = new DataInputStream(
                    new BufferedInputStream(new FileInputStream(raf.getFD())));
            return Serie.deserializeSerie(dis);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Escreve no disco e atualiza o índice
     * @param serie A série a persistir
     */
    public void writeToDisk(Serie serie) {
        if (serie == null) return;

        indexLock.writeLock().lock();
        try {
            if (index.containsKey(serie.dia)) {
                return;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            serie.serializeSerie(dos);
            dos.flush();
            byte[] serieBytes = baos.toByteArray();

            try (RandomAccessFile raf = new RandomAccessFile(FILEPATH, "rw")) {
                long posicaoEscrita = raf.length();
                raf.seek(posicaoEscrita);
                raf.write(serieBytes);

                index.put(serie.dia, posicaoEscrita);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            indexLock.writeLock().unlock();
        }
    }

    /**
     * Carrega o índice de posições do ficheiro na memória
     */
    private void loadToIndex() {
        indexLock.writeLock().lock();
        try {
            File file = new File(FILEPATH);
            if (!file.exists()) {
                return;
            }

            try (DataInputStream dis = new DataInputStream(
                    new BufferedInputStream(new FileInputStream(file)))) {
                long posicao = 0;
                while (true) {
                    long posicaoInicial = posicao;
                    Serie s = Serie.deserializeSerie(dis);
                    index.put(s.dia, posicaoInicial);

                    posicao = posicaoInicial + s.getNumBytes();
                }
            } catch (EOFException e) {
                // Fim do ficheiro - normal
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            indexLock.writeLock().unlock();
        }
    }

    /**
     * Limpa o ficheiro e o índice (para testes)
     */
    public void clear() {
        indexLock.writeLock().lock();
        lock.writeLock().lock();
        try {
            index.clear();
            map.clear();
            LRUList.clear();

            File file = new File(FILEPATH);
            if (file.exists()) {
                file.delete();
            }
        } finally {
            lock.writeLock().unlock();
            indexLock.writeLock().unlock();
        }
    }

    /**
     * Retorna tamanho do índice (para testes)
     */
    public int getIndexSize() {
        indexLock.readLock().lock();
        try {
            return index.size();
        } finally {
            indexLock.readLock().unlock();
        }
    }
    public int getMapSize() {
        return map.size();
    }
}