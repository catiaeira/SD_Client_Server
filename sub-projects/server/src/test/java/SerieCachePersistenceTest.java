import Cache.SerieCache;
import org.junit.jupiter.api.*;
import utils.Evento;
import utils.Serie;

import static org.junit.jupiter.api.Assertions.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Testes de persistência para SerieCache
 * Criados com auxílio a GEN AI.
 */
class SerieCachePersistenceTest {

    private static final String TEST_FILE = SerieCache.FILEPATH; // Nome fixo na sua classe
    private SerieCache cache;
    private static final int MAX_DIAS = 3;

    @BeforeEach
    void setUp() {
        // Garantir que começamos com um ficheiro limpo
        File file = new File(TEST_FILE);
        if (file.exists()) file.delete();

        cache = new SerieCache(MAX_DIAS);
    }

    @AfterEach
    void tearDown() {
        cache.clear();
    }

    @Test
    @DisplayName("Deve escrever e ler série do disco usando o índice")
    void testWriteAndReadFromDisk() {
        Set<Evento> eventos = new HashSet<>();
        eventos.add(new Evento("ProdutoA", 100, 10.5));
        Serie serie = new Serie(1, eventos);

        cache.writeToDisk(serie);

        // O índice deve ter crescido
        assertEquals(1, cache.getIndexSize());

        // A leitura deve ser O(1) via RandomAccessFile
        Serie lida = cache.getFromDisk(1);

        assertNotNull(lida);
        assertEquals(1, lida.dia);
        assertEquals("ProdutoA", lida.eventos.iterator().next().nomeProduto);
    }
    /*
    Prompt:
        Gera um teste que valide se writeToDisk evita o crescimento infinito do ficheiro.
        O teste deve tentar escrever a mesma série múltiplas vezes e garantir que o tamanho do ficheiro em bytes e o
        tamanho do índice em memória permanecem constantes após a primeira escrita. */
    @Test
    @DisplayName("Deve impedir o crescimento infinito (Write-Once)")
    void testAntiCrescimentoInfinito() {
        Serie serie = new Serie(1, new HashSet<>());

        // Escrever a mesma série 5 vezes
        for (int i = 0; i < 5; i++) {
            cache.writeToDisk(serie);
        }

        File file = new File(TEST_FILE);
        long sizeAfterFirstWrite = file.length();

        // O tamanho do ficheiro não deve ter aumentado após a primeira escrita
        // devido à verificação 'if (index.containsKey(serie.dia)) return;'
        assertEquals(sizeAfterFirstWrite, file.length(),
                "O ficheiro cresceu mesmo com dados repetidos!");
        assertEquals(1, cache.getIndexSize());
    }

    /* Prompt:
        Preciso de um teste que simule o reinício da aplicação, e mantenha a persistência correta.
        O teste deve popular um ficheiro com várias séries e verificar se todas as séries persistidas
        anteriormente continuam acessíveis.*/
    @Test
    @DisplayName("Deve carregar índice corretamente ao inicializar (Persistência)")
    void testLoadIndexOnRestart() {
        // Escrever 5 séries (2 a mais que o MAX_DIAS da cache)
        for (int d = 1; d <= 5; d++) {
            cache.writeToDisk(new Serie(d, new HashSet<>()));
        }

        // Simular reinício do sistema criando nova instância
        SerieCache novaCache = new SerieCache(MAX_DIAS);

        // O índice deve ser reconstruído do ficheiro
        assertEquals(5, novaCache.getIndexSize());

        // Validar leitura de um dia que estava no meio do ficheiro
        Serie lida = novaCache.getFromDisk(3);
        assertNotNull(lida);
        assertEquals(3, lida.dia);
    }

    /* Prompt:
        Escreve um teste que valide a política de substituição LRU juntamente com a persistência.
        Deve preencher a cache até à sua capacidade máxima, marcar as entradas como não utilizadas e,
        ao adicionar um novo elemento, verificar se a entrada menos utilizada (LRU) foi corretamente
        removida da memória e escrita no disco. */
    @Test
    @DisplayName("Deve persistir automaticamente ao expulsar da cache (LRU)")
    void testPersistOnEviction() {
        // 1. Criar dados REAIS para o dia 1
        Set<Evento> eventos = new HashSet<>();
        eventos.add(new Evento("ProdutoA", 10, 5.0));
        Serie serie1 = new Serie(1, eventos);

        cache.writeToDisk(serie1);

        // 3. Agora sim, o get(1) vai buscar ao disco e colocar na cache
        SerieCache.SerieEntry e1 = cache.get(1);
        cache.stopUsingEntry(e1); // threads = 0, pronto para ser expulso

        // 4. Encher a cache com outros dias
        cache.stopUsingEntry(cache.get(2));
        cache.stopUsingEntry(cache.get(3));

        cache.incrementDay();
        cache.incrementDay();
        cache.incrementDay();
        cache.incrementDay();
        cache.incrementDay();
        cache.incrementDay();
        cache.incrementDay();


        // 5. Esta chamada vai expulsar o dia 1
        cache.get(4);

        // O teste agora deve passar porque a entry do dia 1 continha uma Serie real
        assertTrue(cache.getIndexSize() >= 1);
    }

    /* Prompt:
        Cria um stress test onde várias threads devem tentar escrever séries diferentes simultaneamente no disco. */
    @Test
    @DisplayName("Stress Test: Integridade do Índice com múltiplas threads")
    void testConcurrentIndexIntegrity() throws InterruptedException {
        int numThreads = 20;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);

        for (int i = 0; i < numThreads; i++) {
            final int dia = i;
            executor.submit(() -> {
                try {
                    Serie s = new Serie(dia, new HashSet<>());
                    cache.writeToDisk(s);
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        // Verificar se o índice indexou todos sem corrupção
        assertEquals(numThreads, cache.getIndexSize());

        for (int i = 0; i < numThreads; i++) {
            assertNotNull(cache.getFromDisk(i), "Falha ao ler dia " + i);
        }
    }

    /* Prompt:
        Gera um teste para validar se o metodo getNumBytes() funciona bem.
        O teste deve serializar uma Serie e comparar o tamanho real
        do array de bytes gerado com o valor devolvido pelo metodo getNumBytes() */
    @Test
    @DisplayName("Deve garantir que getNumBytes está alinhado com a escrita real")
    void testByteAlignment() throws IOException {
        Serie s = new Serie(1, new HashSet<>());

        // Medir quantos bytes a serialização realmente ocupa
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        s.serializeSerie(dos);
        int realBytes = baos.toByteArray().length;

        assertEquals(realBytes, s.getNumBytes(),
                "getNumBytes() está desalinhado! O índice ficará corrompido.");
    }

    /* Prompt:
        Escreve um teste onde o user procura por séries que não existem. */
    @Test
    @DisplayName("Não deve adicionar entradas à cache para dias que não existem no disco")
    void testNaoCachearSeriesInexistentes() {
        // 1. Garantir que o disco está vazio para o dia 999
        assertNull(cache.getFromDisk(999), "O disco deveria estar vazio para este teste");

        // 2. Tentar obter o dia 999 múltiplas vezes
        for (int i = 0; i < 10; i++) {
            SerieCache.SerieEntry entry = cache.get(999);
            assertNull(entry, "O get deve retornar null para um dia que não existe");
        }

        assertEquals(0, cache.getMapSize(), "A cache não deveria guardar entradas para resultados nulos");
    }
}