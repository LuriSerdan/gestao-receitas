package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/**
 * Composição do preço sugerido de uma receita: custo + lucro estimado = preço sugerido.
 * Usado no gráfico de barras empilhadas.
 */
public record ComparativoReceita(Long receitaId, String nome, BigDecimal custoTotal, BigDecimal lucroEstimado,
                                 BigDecimal precoVendaSugerido) {

    public ComparativoReceita {
        custoTotal = Valores.duasCasas(custoTotal);
        lucroEstimado = Valores.duasCasas(lucroEstimado);
        precoVendaSugerido = Valores.duasCasas(precoVendaSugerido);
    }
}
