package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.MovimentacaoEstoque;
import br.com.gestaoreceitas.model.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Movimentação de estoque. A quantidade tem sinal: positiva entra, negativa sai. */
public record MovimentacaoResponse(
        Long id,
        Long ingredienteId,
        String ingredienteNome,
        TipoMovimentacao tipo,
        String tipoDescricao,
        BigDecimal quantidade,
        String unidadeSigla,
        BigDecimal estoqueResultante,
        String observacao,
        Long producaoId,
        LocalDateTime dataMovimento
) {

    public static MovimentacaoResponse de(MovimentacaoEstoque m) {
        return new MovimentacaoResponse(
                m.getId(),
                m.getIngrediente().getId(),
                m.getIngrediente().getNome(),
                m.getTipo(),
                m.getTipo().getDescricao(),
                m.getQuantidade(),
                m.getUnidadeMedida().getSigla(),
                m.getEstoqueResultante(),
                m.getObservacao(),
                m.getProducao() != null ? m.getProducao().getId() : null,
                m.getDataMovimento());
    }
}
