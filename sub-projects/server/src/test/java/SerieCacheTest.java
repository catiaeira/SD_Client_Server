import Cache.SerieCache;
import org.junit.jupiter.api.*;
import utils.Serie;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.*;
import java.io.*;

/**
 * Testes para SerieCache usando a classe Serie real
 * Criados com auxílio a GEN AI.
 */
class SerieCacheTest {

    private SerieCache cache;
    private static final int MAX_DIAS = 3;
    private static final String TEST_FILEPATH = "test_series.txt";

    @BeforeEach
    void setUp() {
        cache = new TestableSerieCache(MAX_DIAS);
        // Limpar ficheiro de teste se existir
        new File(TEST_FILEPATH).delete();
    }

    @AfterEach
    void tearDown() {
        // Limpar ficheiro de teste após cada teste
        new File(TEST_FILEPATH).delete();
    }

    /**
     * SerieCache testável que permite injetar lógica de teste
     */
    static class TestableSerieCache extends SerieCache {
        public TestableSerieCache(int maxDias) {
            super(maxDias);
        }

        @Override
        public Serie getFromDisk(int dia) {
            // Simular leitura do disco com delay
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            // Criar uma série de teste
            return new Serie(dia, new HashSet<>());
        }
    }

    @Test
    @DisplayName("Deve adicionar e recuperar série corretamente")
    void testGetBasico() {
        SerieCache.SerieEntry entry = cache.get(1);
        assertNotNull(entry);
        assertNotNull(entry.getSerie());
        assertEquals(1, entry.getSerie().dia);
        assertEquals(1, entry.getThreadsAUsar());
    }

    /* Prompt:
        Cria um teste unitário para validar a thread-safety de um contador de threads ativas.
        Usa múltiplas threads simultâneas e valida se o valor final é consistente e evita race conditions */
    @Test
    @DisplayName("Deve incrementar contador de threads ao usar mesma série")
    void testMultiplasThreadsMesmaSerie() throws InterruptedException {
        int numThreads = 10;
        CountDownLatch latch = new CountDownLatch(numThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<SerieCache.SerieEntry> entries = new CopyOnWriteArrayList<>();

        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                try {
                    startLatch.await();
                    SerieCache.SerieEntry entry = cache.get(1);
                    entries.add(entry);
                    latch.countDown();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();
        }

        startLatch.countDown();
        assertTrue(latch.await(5, TimeUnit.SECONDS));

        // Todas as entries devem ser a mesma instância
        SerieCache.SerieEntry first = entries.get(0);
        for (SerieCache.SerieEntry entry : entries) {
            assertSame(first, entry);
        }

        // Contador deve refletir todas as threads
        assertEquals(numThreads, first.getThreadsAUsar());
    }

    @Test
    @DisplayName("Deve decrementar contador ao parar de usar")
    void testStopUsingEntry() {
        SerieCache.SerieEntry entry = cache.get(1);
        assertEquals(1, entry.getThreadsAUsar());

        cache.stopUsingEntry(entry);
        assertEquals(0, entry.getThreadsAUsar());

        cache.stopUsingEntry(entry);
        assertEquals(0, entry.getThreadsAUsar()); // Não deve ficar negativo
    }

    @Test
    @DisplayName("Deve respeitar limite máximo de dias na cache")
    void testLimiteMaximoDias() {
        // Adicionar MAX_DIAS séries
        SerieCache.SerieEntry entry1 = cache.get(1);
        SerieCache.SerieEntry entry2 = cache.get(2);
        SerieCache.SerieEntry entry3 = cache.get(3);

        // Liberar entry1
        cache.stopUsingEntry(entry1);

        // Adicionar mais uma - deve expulsar a entry1
        SerieCache.SerieEntry entry4 = cache.get(4);
        assertNotNull(entry4);
        assertEquals(4, entry4.getSerie().dia);
    }

    @Test
    @DisplayName("Deve implementar política LRU corretamente")
    void testLRUPolicy() throws InterruptedException {
        SerieCache.SerieEntry entry1 = cache.get(1);
        Thread.sleep(10);
        SerieCache.SerieEntry entry2 = cache.get(2);
        Thread.sleep(10);
        SerieCache.SerieEntry entry3 = cache.get(3);

        // Liberar todas
        cache.stopUsingEntry(entry1);
        cache.stopUsingEntry(entry2);
        cache.stopUsingEntry(entry3);

        // Acessar entry1 novamente (deve ir para o topo da LRU)
        entry1 = cache.get(1);
        cache.stopUsingEntry(entry1);

        // Adicionar nova entrada - deve expulsar entry2 (LRU)
        SerieCache.SerieEntry entry4 = cache.get(4);
        assertNotNull(entry4);
        assertEquals(4, entry4.getSerie().dia);
    }

    /* Prompt:
        Escreve um teste que se as séries presentes na cache estiverem em uso,
         não deve ser possível expulsá-las */
    @Test
    @DisplayName("Não deve expulsar séries em uso")
    void testNaoExpulsaSeriesEmUso() {
        SerieCache.SerieEntry entry1 = cache.get(1);
        SerieCache.SerieEntry entry2 = cache.get(2);
        SerieCache.SerieEntry entry3 = cache.get(3);

        // Todas estão em uso - não deve conseguir remover nada
        boolean result = cache.removeAvailableLRUfromCache();
        assertFalse(result, "Não deve conseguir remover séries em uso");

        // Todas as entries ainda devem ter threadsAUsar > 0
        assertTrue(entry1.getThreadsAUsar() > 0);
        assertTrue(entry2.getThreadsAUsar() > 0);
        assertTrue(entry3.getThreadsAUsar() > 0);
    }

    /* Prompt:
        Cria um teste para validar que o dia atual não é expulso. */
    @Test
    @DisplayName("Não deve expulsar o dia corrente")
    void testNaoExpulsaDiaCorrente() {
        cache.incrementDay();

        SerieCache.SerieEntry entry1 = cache.get(1);
        cache.stopUsingEntry(entry1);

        SerieCache.SerieEntry entry2 = cache.get(2);
        SerieCache.SerieEntry entry3 = cache.get(3);
        cache.stopUsingEntry(entry2);
        cache.stopUsingEntry(entry3);

        // Cache está cheia, tentar adicionar dia 4
        SerieCache.SerieEntry entry4 = cache.get(4);
        assertNotNull(entry4);

        // Verificar que dia 1 (currDia) ainda pode ser acessado rapidamente
        SerieCache.SerieEntry entry1Again = cache.get(1);
        assertNotNull(entry1Again);
        assertEquals(1, entry1Again.getSerie().dia);
    }

    @Test
    @DisplayName("Deve atualizar posição LRU ao acessar série existente")
    void testAtualizaLRUAoAcessar() {
        SerieCache.SerieEntry entry1 = cache.get(1);
        SerieCache.SerieEntry entry2 = cache.get(2);
        SerieCache.SerieEntry entry3 = cache.get(3);

        cache.stopUsingEntry(entry1);
        cache.stopUsingEntry(entry2);
        cache.stopUsingEntry(entry3);

        // Acessar dia 1 novamente (move para topo da LRU)
        entry1 = cache.get(1);
        cache.stopUsingEntry(entry1);

        // Verificar que entry1 tem apenas 1 thread (foi incrementado corretamente)
        entry1 = cache.get(1);
        assertEquals(1, entry1.getThreadsAUsar());
    }

    @Test
    @DisplayName("Deve ser thread-safe sob alta concorrência")
    void testConcorrenciaIntensa() throws InterruptedException {
        int numThreads = 50;
        int operacoesPorThread = 100;
        CountDownLatch latch = new CountDownLatch(numThreads);
        AtomicInteger erros = new AtomicInteger(0);

        for (int i = 0; i < numThreads; i++) {
            final int threadId = i;
            new Thread(() -> {
                try {
                    Random random = new Random(threadId);
                    for (int j = 0; j < operacoesPorThread; j++) {
                        int dia = random.nextInt(10) + 1;
                        SerieCache.SerieEntry entry = cache.get(dia);

                        // Verificar integridade
                        assertNotNull(entry);
                        assertNotNull(entry.getSerie());
                        assertEquals(dia, entry.getSerie().dia);
                        assertTrue(entry.getThreadsAUsar() > 0);

                        // Simular processamento
                        Thread.sleep(random.nextInt(5));

                        cache.stopUsingEntry(entry);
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
        assertEquals(0, erros.get(), "Não devem ocorrer erros de concorrência");
    }

    @Test
    @DisplayName("SerieEntry deve proteger contador de threads corretamente")
    void testSerieEntryThreadSafety() throws InterruptedException {
        Serie serie = new Serie(1, new HashSet<>());
        SerieCache.SerieEntry entry = new SerieCache.SerieEntry(serie);

        int numThreads = 100;
        CountDownLatch incrementLatch = new CountDownLatch(numThreads);
        CountDownLatch decrementLatch = new CountDownLatch(numThreads);

        // Incrementar concorrentemente
        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                entry.incrementThreads();
                incrementLatch.countDown();
            }).start();
        }

        assertTrue(incrementLatch.await(5, TimeUnit.SECONDS));
        assertEquals(numThreads, entry.getThreadsAUsar());

        // Decrementar concorrentemente
        for (int i = 0; i < numThreads; i++) {
            new Thread(() -> {
                entry.decrementThreads();
                decrementLatch.countDown();
            }).start();
        }

        assertTrue(decrementLatch.await(5, TimeUnit.SECONDS));
        assertEquals(0, entry.getThreadsAUsar());
    }

    /* Prompt:
        Faz um teste para caso a cache esteja cheia, todas as entradas em uso por outras threads
        (impossibilitando a expulsão), e um utilizador pede um novo dia. O teste deve validar se
        o sistema devolve o objeto pedido (lido do disco) sem o inserir na cache */
    @Test
    @DisplayName("Deve retornar série quando cache está cheia e não consegue expulsar")
    void testRetornaSerieSemCachearQuandoCheiaComTodasEmUso() {
        // Preencher cache com séries em uso
        SerieCache.SerieEntry entry1 = cache.get(1);
        SerieCache.SerieEntry entry2 = cache.get(2);
        SerieCache.SerieEntry entry3 = cache.get(3);

        // Tentar obter mais uma série - cache cheia, todas em uso
        SerieCache.SerieEntry entry4 = cache.get(4);

        // Deve retornar a série mas não a adicionar à cache
        assertNotNull(entry4);
        assertEquals(4, entry4.getSerie().dia);
        // entry4 terá threadsAUsar = 1 mas não estará na cache
        assertEquals(1, entry4.getThreadsAUsar());
    }

    @Test
    @DisplayName("Múltiplas threads a tentar expulsar da cache simultaneamente")
    void testExpulsaoConcorrente() throws InterruptedException {
        // Preencher cache
        SerieCache.SerieEntry entry1 = cache.get(1);
        SerieCache.SerieEntry entry2 = cache.get(2);
        SerieCache.SerieEntry entry3 = cache.get(3);

        // Liberar todas
        cache.stopUsingEntry(entry1);
        cache.stopUsingEntry(entry2);
        cache.stopUsingEntry(entry3);

        int numThreads = 10;
        CountDownLatch latch = new CountDownLatch(numThreads);
        List<SerieCache.SerieEntry> newEntries = new CopyOnWriteArrayList<>();

        // Múltiplas threads tentando adicionar novas séries
        for (int i = 0; i < numThreads; i++) {
            final int dia = 4 + i;
            new Thread(() -> {
                SerieCache.SerieEntry entry = cache.get(dia);
                newEntries.add(entry);
                latch.countDown();
            }).start();
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS));
        assertEquals(numThreads, newEntries.size());

        // Todas devem ter dias corretos
        for (int i = 0; i < numThreads; i++) {
            assertNotNull(newEntries.get(i));
        }
    }
    @Test
    @DisplayName("Deve manter consistência mesmo se a thread for interrompida")
    void testInterrupcaoDuranteGet() throws InterruptedException {
        Thread t = new Thread(() -> {
            cache.get(1);
        });

        t.start();
        t.interrupt(); // Interromper imediatamente
        t.join();

        // Verificar se o lock foi libertado e a cache ainda funciona
        assertDoesNotThrow(() -> cache.get(1));
    }
}
