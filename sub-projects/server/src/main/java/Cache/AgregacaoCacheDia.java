package Cache;

import utils.Agregacao;

import java.util.HashMap;

import java.util.Map;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Cache de agregações relativas a um único dia já concluído
 */
public class AgregacaoCacheDia {
    private final int dia;
    private final Map<String, Agregacao> resultados = new HashMap<>();
    private final Map<String, EstadoEmCalculo> emCalculo = new HashMap<>();

    private final SerieCache serieCache;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public AgregacaoCacheDia(int dia, SerieCache serieCache) {
        this.dia = dia;
        this.serieCache = serieCache;
    }

    /**
     * Estado de uma agregação em curso
     */
    private static class EstadoEmCalculo {
        boolean terminado = false;
        Agregacao resultado = null;
        Condition condition;

        EstadoEmCalculo(Condition condition) {
            this.condition = condition;
        }
    }

    /**
     * Obtém a agregação de um produto.
     * Se não existir, calcula-a.
     * @param produto Nome do produto cuja agregação se trata
     * @return A agregação do produto
     */
    public Agregacao getOuCalcula(String produto) throws InterruptedException {
        EstadoEmCalculo estado;

        try {
            lock.readLock().lock();
            Agregacao res = resultados.get(produto);
            if (res != null) return res;            // encontrou, tá feito
        } finally {
            lock.readLock().unlock();
        }
        try {
            lock.writeLock().lock();
            // verificar novamente se não foi calculado ao largar o lock
            Agregacao res = resultados.get(produto);
            if (res != null) return res;

            // caso não exista a agregação, verificamos se alguém já a está a calcular
            estado = emCalculo.get(produto);
            if (estado == null) {           // ainda não, então temos que a calcular
                estado = new EstadoEmCalculo(lock.writeLock().newCondition());
                emCalculo.put(produto, estado);
            } else {
                // alguém já está a calcular, então esperamos pelo resultado
                while (!estado.terminado) {
                    estado.condition.await();
                }
                return estado.resultado; // calculo terminou
            }
        } finally {
            lock.writeLock().unlock();
        }

        Agregacao resultadoCalculado;
        if (serieCache.get(dia) == null) {
            resultadoCalculado = new Agregacao(dia, produto);
        } else {
            resultadoCalculado = new Agregacao(dia, produto, serieCache);
        }

        // guardamos
        lock.writeLock().lock();
        try {
            estado.resultado = resultadoCalculado;
            estado.terminado = true;

            resultados.put(produto, resultadoCalculado);
            emCalculo.remove(produto);

            estado.condition.signalAll();
            return resultadoCalculado;
        } finally {
            lock.writeLock().unlock();
        }
    }
}

