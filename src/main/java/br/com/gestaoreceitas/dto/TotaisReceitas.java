package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/**
 * Resultado da consulta agregada de receitas (COUNT e SUM feitos no banco).
 * Valores sem arredondamento; somas vazias (nenhuma receita) viram zero.
 *
 * @param quantidade   número de receitas
 * @param custoTotal   soma dos custos dos ingredientes de uma produção de cada receita
 * @param precoTotal   soma dos preços de venda sugeridos (não é faturamento: não há vendas registradas)
 * @param lucroTotal   soma dos lucros estimados (preço sugerido - custo)
 */
public record TotaisReceitas(Long quantidade, BigDecimal custoTotal, BigDecimal precoTotal, BigDecimal lucroTotal) {

    public TotaisReceitas {
        quantidade = quantidade == null ? 0L : quantidade;
        custoTotal = custoTotal == null ? BigDecimal.ZERO : custoTotal;
        precoTotal = precoTotal == null ? BigDecimal.ZERO : precoTotal;
        lucroTotal = lucroTotal == null ? BigDecimal.ZERO : lucroTotal;
    }
}
