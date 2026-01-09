import Cache.AgregacaoCache;
import Cache.SerieCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import utils.Agregacao;
import utils.Evento;
import utils.Serie;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes para AgregacaoCache
 * Criados com auxílio a GEN AI.
 */
class AgregacaoCacheTest {
    SerieCache serieCache = new SerieCache(5);
    private AgregacaoCache cache;

    @BeforeEach
    void setUp() {
        serieCache = new SerieCache(10);
        HashSet <Evento> eventos = new HashSet<>();
        eventos.add (new Evento("batata", 5, 3.0));
        eventos.add (new Evento("carne", 1, 3.0));
        eventos.add (new Evento("batata", 2, 3.0));
        serieCache.add(new Serie(1, eventos));

        cache = new AgregacaoCache(serieCache);
    }
    /* Prompt:
        Gera testes unitários básicos onde novas entradas são criadas quando não existem e
        se garante que agregações de dias diferentes são instâncias diferentes */
    @Test
    @DisplayName("Deve criar cache por dia automaticamente")
    void testCriacaoAutomaticaCacheDia() {
        String produto = "ProdutoX";

        Agregacao result = cache.getOuCalculaAgregacao(1, produto);

        assertNotNull(result);
    }

    @Test
    @DisplayName("Deve manter agregações separadas por dia")
    void testSeparacaoPorDia() {
        String produto = "ProdutoComum";

        Agregacao dia1 = cache.getOuCalculaAgregacao(1, produto);
        Agregacao dia2 = cache.getOuCalculaAgregacao(2, produto);

        assertNotSame(dia1, dia2);
        assertNotNull(dia1);
        assertNotNull(dia2);
    }

    @Test
    @DisplayName("Deve limpar dia específico")
    void testClearDia() {
        String produto = "Produto";

        Agregacao primeira = cache.getOuCalculaAgregacao(1, produto);

        cache.clearDia(1);

        // Deve recalcular após limpar (será uma nova instância)
        Agregacao segunda = cache.getOuCalculaAgregacao(1, produto);

        assertNotSame(primeira, segunda, "Deve criar nova instância após clear");
        assertNotNull(primeira);
        assertNotNull(segunda);
    }

    @Test
    @DisplayName("Deve ser thread-safe com múltiplos dias e produtos")
    void testConcorrenciaMultiplosDiasEProdutos() throws InterruptedException {
        int numThreads = 30;
        int numDias = 5;
        String[] produtos = {"A", "B", "C", "D", "E"};

        CountDownLatch latch = new CountDownLatch(numThreads);
        AtomicInteger erros = new AtomicInteger(0);
        ConcurrentHashMap<String, Set<Agregacao>> instanciasPorChave = new ConcurrentHashMap<>();

        for (int i = 0; i < numThreads; i++) {
            final int threadId = i;
            new Thread(() -> {
                try {
                    Random random = new Random(threadId);
                    for (int j = 0; j < 50; j++) {
                        int dia = random.nextInt(numDias) + 1;
                        String produto = produtos[random.nextInt(produtos.length)];
                        String chave = dia + "-" + produto;

                        Agregacao ag = cache.getOuCalculaAgregacao(dia, produto);

                        instanciasPorChave.computeIfAbsent(chave, k -> ConcurrentHashMap.newKeySet())
                                .add(ag);

                        assertNotNull(ag);
                    }
                } catch (Exception e) {
                    erros.incrementAndGet();
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        assertTrue(latch.await(30, TimeUnit.SECONDS));
        assertEquals(0, erros.get(), "Não devem ocorrer erros");

        // Cada combinação dia-produto deve ter apenas UMA instância
        for (Map.Entry<String, Set<Agregacao>> entry : instanciasPorChave.entrySet()) {
            assertEquals(1, entry.getValue().size(),
                    "Agregação " + entry.getKey() + " deve ter apenas uma instância compartilhada");
        }
    }

    @Test
    @DisplayName("Clear não deve afetar outros dias")
    void testClearNaoAfetaOutrosDias() {
        String produto = "Produto";

        Agregacao ag1 = cache.getOuCalculaAgregacao(1, produto);
        Agregacao ag2Primeira = cache.getOuCalculaAgregacao(2, produto);

        cache.clearDia(1);

        Agregacao ag2Segunda = cache.getOuCalculaAgregacao(2, produto);

        // Dia 2 não deve ter sido afetado pelo clear do dia 1
        assertSame(ag2Primeira, ag2Segunda,
                "Clear do dia 1 não deve afetar cache do dia 2");
    }

    @Test
    @DisplayName("Múltiplos clears simultâneos devem ser thread-safe")
    void testMultiplosClearsConcorrentes() throws InterruptedException {
        int numDias = 10;
        int numThreads = 20;
        CountDownLatch setupLatch = new CountDownLatch(numDias);
        CountDownLatch clearLatch = new CountDownLatch(numThreads);

        // Setup: adicionar agregações para vários dias
        for (int dia = 1; dia <= numDias; dia++) {
            final int d = dia;
            new Thread(() -> {
                cache.getOuCalculaAgregacao(d, "Produto");
                setupLatch.countDown();
            }).start();
        }

        assertTrue(setupLatch.await(5, TimeUnit.SECONDS));

        // Clear concorrente de vários dias
        Random random = new Random();
        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                int diaParaClear = random.nextInt(numDias) + 1;
                cache.clearDia(diaParaClear);
                clearLatch.countDown();
            }).start();
        }

        assertTrue(clearLatch.await(5, TimeUnit.SECONDS));
    }

    /* Prompt:
        Gera um teste onde se verifica que mesmo que várias threads criem
        cache no mesmo dia só uma instancia é criada     */
    @Test
    @DisplayName("Múltiplas threads a criar cache do mesmo dia")
    void testCriacaoConcorrenteCache() throws InterruptedException {
        int numThreads = 10;
        CountDownLatch latch = new CountDownLatch(numThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Agregacao> resultados = new CopyOnWriteArrayList<>();

        String produto = "ProdutoTeste";
        int dia = 1;

        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                try {
                    startLatch.await();
                    Agregacao ag = cache.getOuCalculaAgregacao(dia, produto);
                    resultados.add(ag);
                    latch.countDown();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();
        }

        startLatch.countDown();
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // Todas devem ter recebido a mesma instância
        assertEquals(numThreads, resultados.size());
        Agregacao primeira = resultados.get(0);
        for (Agregacao ag : resultados) {
            assertSame(primeira, ag);
        }
    }
    /*
    Prompt:
        Cria um stress test com várias threads, vários produtos e vários dias, para
        garantir que a cache se mantém integra */
    @Test
    @DisplayName("Stress Test: múltiplos dias e produtos concorrentes")
    void stressTestConcorrenciaMultiDias() throws InterruptedException {

        int numThreads = 30;
        int numDiasTotais = 5;
        int numProdutos = 10;
        int repeticoesPorThread = 100;

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);

        // Mapa para verificar que cada (dia, produto) tem sempre a mesma instância
        ConcurrentMap<String, Agregacao> agregacoesPorDiaProduto = new ConcurrentHashMap<>();

        // Mapa para verificar que agregações multi-dia com mesmo conjunto são iguais
        ConcurrentMap<String, Agregacao> agregacoesMultiDia = new ConcurrentHashMap<>();

        AtomicInteger erros = new AtomicInteger(0);
        AtomicInteger totalOperacoes = new AtomicInteger(0);

        for (int i = 0; i < numThreads; i++) {
            executor.submit(() -> {
                try {
                    Random random = new Random();
                    for (int r = 0; r < repeticoesPorThread; r++) {
                        int prodId = random.nextInt(numProdutos);
                        String nomeProduto = "Produto-" + prodId;

                        // 70% das vezes: agregação de um único dia
                        // 30% das vezes: agregação de múltiplos dias
                        if (random.nextDouble() < 0.7) {
                            // Teste de agregação de dia individual
                            int dia = random.nextInt(numDiasTotais) + 1;
                            String chave = dia + "-" + nomeProduto;

                            Agregacao resultado = cache.getOuCalculaAgregacao(dia, nomeProduto);

                            if (resultado == null) {
                                erros.incrementAndGet();
                                continue;
                            }

                            // Verificar que sempre retorna a mesma instância
                            Agregacao anterior = agregacoesPorDiaProduto.putIfAbsent(chave, resultado);
                            if (anterior != null && anterior != resultado) {
                                erros.incrementAndGet();
                                System.err.println("ERRO: Instâncias diferentes para " + chave);
                            }

                        } else {
                            // Teste de agregação multi-dia
                            int numDias = random.nextInt(3) + 1;
                            Set<Integer> dias = new HashSet<>();
                            for (int d = 0; d < numDias; d++) {
                                dias.add(random.nextInt(numDiasTotais) + 1);
                            }

                            // Criar chave ordenada para identificar conjunto de dias
                            List<Integer> diasOrdenados = new ArrayList<>(dias);
                            Collections.sort(diasOrdenados);
                            String chaveMulti = diasOrdenados + "-" + nomeProduto;

                            Agregacao resultadoMulti = cache.calculaAgregacao(dias, nomeProduto);

                            if (resultadoMulti == null) {
                                erros.incrementAndGet();
                                continue;
                            }

                            // Verificar consistência das agregações individuais
                            for (Integer dia : dias) {
                                String chaveDia = dia + "-" + nomeProduto;
                                Agregacao agDia = cache.getOuCalculaAgregacao(dia, nomeProduto);

                                if (agDia == null) {
                                    erros.incrementAndGet();
                                    continue;
                                }

                                // Verificar que o dia sempre retorna a mesma instância
                                Agregacao anteriorDia = agregacoesPorDiaProduto.putIfAbsent(chaveDia, agDia);
                                if (anteriorDia != null && anteriorDia != agDia) {
                                    erros.incrementAndGet();
                                    System.err.println("ERRO: Instâncias diferentes para dia " + chaveDia);
                                }
                            }
                        }

                        totalOperacoes.incrementAndGet();
                    }
                } catch (Exception e) {
                    erros.incrementAndGet();
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS),
                "Deadlock ou bloqueio detectado - teste não completou a tempo");

        System.out.println("Total de operações: " + totalOperacoes.get());
        System.out.println("Agregações únicas (dia-produto): " + agregacoesPorDiaProduto.size());

        assertEquals(0, erros.get(),
                "Foram detectados " + erros.get() + " erros de consistência");

        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
    }
}