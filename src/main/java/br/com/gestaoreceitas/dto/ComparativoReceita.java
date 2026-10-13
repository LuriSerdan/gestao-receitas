package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/** Custo, preço sugerido e lucro de uma receita, para o gráfico comparativo. */
public record ComparativoReceita(String nome, BigDecimal custoTotal, BigDecimal precoVendaSugerido,
                                 BigDecimal lucroEstimado) {

    public ComparativoReceita {
        custoTotal = Valores.duasCasas(custoTotal);
        precoVendaSugerido = Valores.duasCasas(precoVendaSugerido);
        lucroEstimado = Valores.duasCasas(lucroEstimado);
    }
}
