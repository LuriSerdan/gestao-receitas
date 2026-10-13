package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/** Indicadores de uma categoria para exibição (valores com 2 casas). */
public record IndicadorCategoria(Long categoriaId, String nome, long quantidade, BigDecimal custoTotal,
                                 BigDecimal custoMedio, BigDecimal lucroTotal) {

    public IndicadorCategoria {
        custoTotal = Valores.duasCasas(custoTotal);
        custoMedio = Valores.duasCasas(custoMedio);
        lucroTotal = Valores.duasCasas(lucroTotal);
    }
}
