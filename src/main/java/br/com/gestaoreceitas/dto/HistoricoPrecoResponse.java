package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Um registro do histórico de preço.
 *
 * @param precoReferencia    preço convertido para a unidade de referência da grandeza
 *                           (R$/kg, R$/L ou R$/un), para comparar registros com embalagens diferentes
 * @param unidadeReferencia  sigla da unidade de referência (kg, L ou un)
 * @param variacaoPercentual variação do preço de referência em relação ao registro anterior,
 *                           em % (null no primeiro registro ou se a grandeza mudou)
 */
public record HistoricoPrecoResponse(
        Long id,
        LocalDateTime dataRegistro,
        BigDecimal precoCompra,
        BigDecimal quantidadeCompra,
        UnidadeMedida unidadeMedida,
        String unidadeSigla,
        BigDecimal precoReferencia,
        String unidadeReferencia,
        BigDecimal variacaoPercentual
) {

    public HistoricoPrecoResponse {
        precoReferencia = Valores.duasCasas(precoReferencia);
        variacaoPercentual = Valores.duasCasas(variacaoPercentual);
    }
}
