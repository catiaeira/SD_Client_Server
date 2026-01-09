import Cache.AgregacaoCacheDia;
import Cache.SerieCache;
import org.junit.jupiter.api.*;
import utils.Agregacao;
import utils.Evento;
import utils.Serie;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.*;

/**
 * Testes para AgregacaoCacheDia
 * Criados com auxílio a GEN AI.
 */
class AgregacaoCacheDiaTest {
    SerieCache serieCache = new SerieCache(5);
    private AgregacaoCacheDia cacheDia;

    @BeforeEach
    void setUp() {
        serieCache = new SerieCache(10);
        HashSet <Evento> eventos = new HashSet<>();
        eventos.add (new Evento("batata", 5, 3.0));
        eventos.add (new Evento("carne", 1, 3.0));
        eventos.add (new Evento("batata", 2, 3.0));
        serieCache.add(new Serie(1, eventos));

        cacheDia = new AgregacaoCacheDia(1, serieCache);
    }

    @Test
    @DisplayName("Deve calcular agregação apenas uma vez para mesmo produto")
    void testCalculoUnico() throws InterruptedException {
        int numThreads = 10;
        CountDownLatch latch = new CountDownLatch(numThreads);
        CountDownLatch startLatch = new CountDownLatch(1);

        List<Agregacao> resultados = new CopyOnWriteArrayList<>();
        String produto = "ProdutoA";

        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                try {
                    startLatch.await();
                    Agregacao result = cacheDia.getOuCalcula(produto);
                    resultados.add(result);
                    latch.countDown();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();
        }

        startLatch.countDown();
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // Todos devem ter recebido um resultado
        assertEquals(numThreads, resultados.size());

        // Todos devem ter recebido a mesma instância (calculada apenas uma vez)
        Agregacao primeira = resultados.get(0);
        assertNotNull(primeira);
        for (Agregacao ag : resultados) {
            assertSame(primeira, ag, "Todas as threads devem receber a mesma instância");
        }
    }

    @Test
    @DisplayName("Deve retornar resultado em cache sem recalcular")
    void testRetornaResultadoCache() throws InterruptedException {
        String produto = "ProdutoB";

        Agregacao primeira = cacheDia.getOuCalcula(produto);
        Agregacao segunda = cacheDia.getOuCalcula(produto);

        assertSame(primeira, segunda, "Deve retornar a mesma instância da cache");
        assertNotNull(primeira);
    }

    /* Produtos
        Gera um teste que confirme que, enquanto um produto está a ser calculado ou acedido,
        outro pode ser processado de forma independente */
    @Test
    @DisplayName("Deve calcular produtos diferentes independentemente")
    void testProdutosDiferentes() throws InterruptedException {
        Agregacao agA = cacheDia.getOuCalcula("ProdutoA");
        Agregacao agB = cacheDia.getOuCalcula("ProdutoB");

        assertNotSame(agA, agB);
        assertNotNull(agA);
        assertNotNull(agB);
    }

    /* Prompt:
        Gera um teste onde múltiplas threads criam agregações de produtos diferentes ao mesmo tempo
        e cada um só deve obter uma unica instancia de Agregacao */
    @Test
    @DisplayName("Múltiplas threads calculam produtos diferentes simultaneamente")
    void testMultiplosProdutosSimultaneos() throws InterruptedException {
        String[] produtos = {"A", "B", "C", "D", "E"};

        int threadsPerProduto = 5;
        int totalThreads = produtos.length * threadsPerProduto;
        CountDownLatch latch = new CountDownLatch(totalThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        ConcurrentHashMap<String, Set<Agregacao>> resultadosPorProduto = new ConcurrentHashMap<>();

        for (String produto : produtos) {
            resultadosPorProduto.put(produto, ConcurrentHashMap.newKeySet());

            for (int i = 0; i < threadsPerProduto; i++) {
                new Thread(() -> {
                    try {
                        startLatch.await();
                        Agregacao ag = cacheDia.getOuCalcula(produto);
                        resultadosPorProduto.get(produto).add(ag);
                        latch.countDown();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            }
        }

        startLatch.countDown();
        assertTrue(latch.await(10, TimeUnit.SECONDS));

        // Cada produto deve ter apenas UMA instância de Agregacao
        // (todas as threads devem ter recebido a mesma instância)
        for (String produto : produtos) {
            Set<Agregacao> instancias = resultadosPorProduto.get(produto);
            assertEquals(1, instancias.size(),
                    "Produto " + produto + " deve ter apenas uma instância de Agregacao");
        }
    }

    /* Prompt:
        Cria um teste que garante que as threads esperam pelo resultado de uma agregação
         se uma outra thread já estiver a calculá-la */
    @Test
    @DisplayName("Apenas uma thread calcula e as restantes aguardam")
    void apenasUmaThreadCalculaEnquantoOutrasAguardam() throws Exception {
        String produto = "ProdutoLento";
        int numThreads = 5;

        AtomicInteger threadsNoCalculo = new AtomicInteger(0);
        AtomicInteger maxThreadsNoCalculo = new AtomicInteger(0);

        CountDownLatch permitirConclusaoCalculo = new CountDownLatch(1);
        CountDownLatch todasTerminaram = new CountDownLatch(numThreads);
        CountDownLatch threadEntrouNoCalculo = new CountDownLatch(1);

        SerieCache serieCacheMock = new SerieCache(10) {
            @Override
            public SerieEntry get(int dia) {
                int atual = threadsNoCalculo.incrementAndGet();
                synchronized (maxThreadsNoCalculo) {
                    if (atual > maxThreadsNoCalculo.get()) maxThreadsNoCalculo.set(atual);
                }

                threadEntrouNoCalculo.countDown();
                try {
                    permitirConclusaoCalculo.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    threadsNoCalculo.decrementAndGet();
                }
                return super.get(dia); // Retorna o comportamento original
            }
        };

        HashSet<Evento> eventos = new HashSet<>();
        eventos.add(new Evento(produto, 5, 10.0));
        serieCacheMock.add(new Serie(1, eventos));

        AgregacaoCacheDia cache = new AgregacaoCacheDia(1, serieCacheMock);
        List<Agregacao> resultados = new CopyOnWriteArrayList<>();

        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                try {
                    resultados.add(cache.getOuCalcula(produto));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    todasTerminaram.countDown();
                }
            }).start();
        }

        assertTrue(threadEntrouNoCalculo.await(2, TimeUnit.SECONDS), "Nenhuma thread chegou a iniciar o cálculo");

        assertEquals(1, maxThreadsNoCalculo.get(), "Mais de uma thread entrou no bloco de cálculo!");

        permitirConclusaoCalculo.countDown();

        assertTrue(todasTerminaram.await(5, TimeUnit.SECONDS), "As threads demoraram demasiado a terminar");

        assertEquals(numThreads, resultados.size());
        Agregacao primeira = resultados.get(0);
        for (Agregacao ag : resultados) {
            assertSame(primeira, ag, "As threads receberam instâncias diferentes de Agregacao");
        }
    }


    @Test
    @DisplayName("Deve limpar estado após cálculo completo")
    void testLimpaEstadoAposCalculo() throws InterruptedException {
        String produto = "ProdutoX";

        // Primeira chamada
        Agregacao primeira = cacheDia.getOuCalcula(produto);
        assertNotNull(primeira);

        // Verificar que não há estados pendentes
        // (este teste valida indiretamente através do comportamento)
        Agregacao segunda = cacheDia.getOuCalcula(produto);
        assertSame(primeira, segunda);
    }
}
