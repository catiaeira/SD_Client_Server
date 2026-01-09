package utils;

import Cache.SerieCache;

import java.util.Set;

public class Agregacao {
    public final int dia;
    public final String nomeProduto;
    public final int quantidade;
    public final double precoMedio;
    public final double precoMax;
    public final int numVendas;


    public Agregacao(int dia, String nomeProduto) {
        this.dia = dia;
        this.nomeProduto = nomeProduto;
        this.quantidade = 0;
        this.precoMedio = 0;
        this.precoMax = 0;
        this.numVendas = 0;
    }

    public Agregacao(int dia, String nomeProduto, SerieCache serieCache) { // agregação de um só dia
        if (serieCache == null) throw new NullPointerException("SerieCache é null");
        this.dia = dia;
        this.nomeProduto = nomeProduto;
        int quantidadeCount = 0;
        double precoMax = 0;
        int numVendas = 0;
        SerieCache.SerieEntry serieEntry = serieCache.get(dia);
        if (serieEntry != null) {
            serieEntry.lock.lock();
            try {
                for (Evento evento : serieEntry.getSerie().eventos) {
                    if (evento.nomeProduto.equals(nomeProduto)) {
                        quantidadeCount += evento.quantidade;
                        precoMax += evento.preco;
                        numVendas++;
                    }
                }
            } finally {
                serieEntry.lock.unlock();
                serieCache.stopUsingEntry(serieEntry);
            }
        }
        this.quantidade = quantidadeCount;
        this.precoMax = numVendas > 0 ? precoMax/numVendas : precoMax;
        this.precoMedio = precoMax;                             // como é só de um,
        this.numVendas = numVendas;
    }
    public Agregacao(Set<Agregacao> agregacoes) { // agregação a partir de outras (junta os dados)
        String nomeProduto = null;
        int quantidade = 0;
        double precoMax = 0.0;
        double precoSum = 0.0;
        int count = 0;
        int numVendas = 0;

        for (Agregacao agr : agregacoes) {
            if (nomeProduto == null) nomeProduto = agr.nomeProduto;
            else if (!nomeProduto.equals(agr.nomeProduto)) throw new IllegalArgumentException(); // garante que são do mesmo produto

            quantidade += agr.quantidade;
            if (precoMax < agr.precoMax) precoMax = agr.precoMax;
            precoSum += agr.precoMedio;
            numVendas += agr.numVendas;
            count ++;
        }
        this.dia = -1;
        this.nomeProduto = nomeProduto;
        this.quantidade = quantidade;
        this.precoMax = precoMax;
        this.numVendas = numVendas;
        this.precoMedio = count > 0 ? precoSum / count : precoSum;
    }
}
