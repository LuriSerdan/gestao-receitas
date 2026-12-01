package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Venda;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Venda registrada (valores com 2 casas). */
public record VendaResponse(
        Long id,
        Long receitaId,
        String receitaNome,
        LocalDate dataVenda,
        Integer quantidadePorcoes,
        BigDecimal precoUnitario,
        BigDecimal custoUnitario,
        BigDecimal valorTotal,
        BigDecimal custoTotal,
        BigDecimal lucro,
        String observacao
) {

    public static VendaResponse de(Venda v) {
        return new VendaResponse(
                v.getId(),
                v.getReceita().getId(),
                v.getReceita().getNome(),
                v.getDataVenda(),
                v.getQuantidadePorcoes(),
                Valores.duasCasas(v.getPrecoUnitario()),
                Valores.duasCasas(v.getCustoUnitario()),
                Valores.duasCasas(v.getValorTotal()),
                Valores.duasCasas(v.getCustoTotal()),
                Valores.duasCasas(v.getLucro()),
                v.getObservacao());
    }
}
