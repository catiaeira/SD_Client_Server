package Cache;

import utils.Agregacao;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Segura a cache das agregações de todos os dias enquanto forem relevantes
 */
public class AgregacaoCache {
    Map<Integer, AgregacaoCacheDia> agregacoesPorDia = new HashMap<>();
    ReadWriteLock lock = new ReentrantReadWriteLock();
    public SerieCache serieCache;

    public AgregacaoCache(SerieCache serieCache) {
        this.serieCache = serieCache;
    }
    /**
     * Retorna a agregação de um determinado produto num determinado dia
     * Se não existir, calcula-a
     * @param dia o dia correspondente à agregação que queremos
     * @param produto o nome do produto
     * @return a agregação do produto no dia que queremos
     */
    public Agregacao getOuCalculaAgregacao(int dia, String produto) {
        AgregacaoCacheDia cacheDia;

        lock.readLock().lock();
        try {
            cacheDia = agregacoesPorDia.get(dia);
            if (cacheDia != null) {
                return cacheDia.getOuCalcula(produto);
            }
        } catch (InterruptedException e) {
            System.out.println("Erro ao obter a agregação do produto " + produto + " no dia " + dia + ": " + e.getMessage());
            Thread.currentThread().interrupt();
            throw new RuntimeException("Thread interrompida", e);
        } finally {
            lock.readLock().unlock();
        }

        // criação da cache do dia se ainda não existe
        lock.writeLock().lock();
        try {
            cacheDia = agregacoesPorDia.get(dia); // double-check
            if (cacheDia == null) {
                cacheDia = new AgregacaoCacheDia(dia, serieCache);
                agregacoesPorDia.put(dia, cacheDia);
            }
        } finally {
            lock.writeLock().unlock();
        }

        try {
            return cacheDia.getOuCalcula(produto);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /**
     * Chama getOuCalculaAgregacao para obter a agregação dos dias individuais, e depois junta.
     * @param numDias O número de dias para qual queremos a agregação
     * @param produto Nome do produto
     * @return A agregação de vários dias de um determinado produto
     */
    public Agregacao calculaAgregacao(int numDias, String produto) {
        int dia = this.serieCache.currDia() -1;

        Set <Agregacao> agregacoes = new HashSet<>();
        for (int i = 0; dia > 0 && i < numDias; i++, dia--) {
            Agregacao ag = getOuCalculaAgregacao(dia, produto);
            agregacoes.add(ag);
        }
        return new Agregacao(agregacoes);
    }

    /**
     * Remove um dia de agregações da cache
     * @param dia
     */
    public void clearDia (int dia) {
        try{
            lock.writeLock().lock();
            agregacoesPorDia.remove(dia);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
