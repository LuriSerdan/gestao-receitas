package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/**
 * Quanto de um ingrediente uma produção precisa e quanto há em estoque,
 * na unidade de compra do ingrediente.
 */
public record NecessidadeResponse(
        Long ingredienteId,
        String ingredienteNome,
        BigDecimal necessario,
        BigDecimal disponivel,
        String unidadeSigla,
        boolean suficiente
) {
}
