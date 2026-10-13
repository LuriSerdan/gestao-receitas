package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;
import java.util.List;

/** Resultado de uma simulação de custos (valores com 2 casas). */
public record ResumoFinanceiroResponse(
        BigDecimal custoTotal,
        BigDecimal custoPorPorcao,
        BigDecimal margemLucro,
        BigDecimal precoVendaSugerido,
        BigDecimal lucroEstimado,
        List<Item> ingredientes
) {

    public record Item(Long ingredienteId, String ingredienteNome, BigDecimal quantidade,
                       UnidadeMedida unidadeMedida, BigDecimal custo) {
    }

    public static ResumoFinanceiroResponse de(BigDecimal custoTotal, BigDecimal custoPorPorcao, BigDecimal margemLucro,
                                              BigDecimal precoVendaSugerido, BigDecimal lucroEstimado,
                                              List<Item> itens) {
        return new ResumoFinanceiroResponse(
                Valores.duasCasas(custoTotal),
                Valores.duasCasas(custoPorPorcao),
                Valores.duasCasas(margemLucro),
                Valores.duasCasas(precoVendaSugerido),
                Valores.duasCasas(lucroEstimado),
                itens.stream()
                        .map(i -> new Item(i.ingredienteId(), i.ingredienteNome(), i.quantidade(),
                                i.unidadeMedida(), Valores.duasCasas(i.custo())))
                        .toList());
    }
}
