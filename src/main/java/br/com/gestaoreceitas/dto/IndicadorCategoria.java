package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/** Totais de uma categoria (quantidade de receitas e custos). */
public record IndicadorCategoria(Long categoriaId, String nome, long quantidade, BigDecimal custoTotal,
                                 BigDecimal custoMedio) {

    public IndicadorCategoria {
        custoTotal = Valores.duasCasas(custoTotal);
        custoMedio = Valores.duasCasas(custoMedio);
    }
}
