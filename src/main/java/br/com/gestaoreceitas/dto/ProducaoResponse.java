package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Producao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Produção registrada (custo com 2 casas, calculado com os preços do dia do registro). */
public record ProducaoResponse(
        Long id,
        Long receitaId,
        String receitaNome,
        Integer lotes,
        Integer porcoes,
        BigDecimal custoTotal,
        BigDecimal custoPorPorcao,
        LocalDate dataProducao,
        String observacao
) {

    public static ProducaoResponse de(Producao p) {
        BigDecimal porPorcao = p.getCustoTotal().divide(BigDecimal.valueOf(p.getPorcoes()), 4, RoundingMode.HALF_UP);
        return new ProducaoResponse(
                p.getId(),
                p.getReceita().getId(),
                p.getReceita().getNome(),
                p.getLotes(),
                p.getPorcoes(),
                Valores.duasCasas(p.getCustoTotal()),
                Valores.duasCasas(porPorcao),
                p.getDataProducao(),
                p.getObservacao());
    }
}
