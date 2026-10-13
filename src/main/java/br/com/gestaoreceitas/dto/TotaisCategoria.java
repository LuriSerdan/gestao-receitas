package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/**
 * Resultado da consulta agregada por categoria (GROUP BY no banco).
 * Categorias sem receitas no período aparecem com quantidade zero.
 */
public record TotaisCategoria(Long categoriaId, String nome, Long quantidade, BigDecimal custoTotal,
                              BigDecimal lucroTotal) {

    public TotaisCategoria {
        quantidade = quantidade == null ? 0L : quantidade;
        custoTotal = custoTotal == null ? BigDecimal.ZERO : custoTotal;
        lucroTotal = lucroTotal == null ? BigDecimal.ZERO : lucroTotal;
    }
}
