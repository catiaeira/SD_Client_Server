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
                        precoSum += evento.preco;
                        if (evento.preco > precoMax) precoMax = evento.preco;
                        numVendas++;
                    }
                }
            } finally {
                serieEntry.lock.unlock();
                serieCache.stopUsingEntry(serieEntry);
            }
        }
        this.quantidade = quantidadeCount;
        this.numVendas = numVendas;
        this.precoMedio = numVendas > 0 ? precoSum / numVendas : 0;
        this.precoMax = numVendas > 0 ? precoMax : 0;
    }

    public Agregacao(Set<Agregacao> agregacoes) {
        if (agregacoes == null || agregacoes.isEmpty())
            throw new IllegalArgumentException("Conjunto de agregações vazio");

        String nomeProduto = null;
        int quantidade = 0;
        double precoMax = 0.0;
        double precoSum = 0.0;
        int numVendas = 0;

        for (Agregacao agr : agregacoes) {
            if (nomeProduto == null) nomeProduto = agr.nomeProduto;
            else if (!nomeProduto.equals(agr.nomeProduto)) throw new IllegalArgumentException(); // garante que são do mesmo produto

            quantidade += agr.quantidade;
            if (agr.precoMax > precoMax) precoMax = agr.precoMax;
            precoSum += agr.precoMedio * agr.numVendas;
            numVendas += agr.numVendas;
        }
        this.dia = -1;
        this.nomeProduto = nomeProduto;
        this.quantidade = quantidade;
        this.numVendas = numVendas;
        this.precoMedio = numVendas > 0 ? precoSum / numVendas : 0;
        this.precoMax = numVendas > 0 ? precoMax : 0;
    }
}
