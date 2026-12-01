package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dados de saída de um ingrediente.
 *
 * @param situacaoEstoque SEM_CONTROLE (estoque não informado), ZERADO, BAIXO (igual ou abaixo do mínimo) ou OK
 */
public record IngredienteResponse(
        Long id,
        String nome,
        UnidadeMedida unidadeMedida,
        String unidadeSigla,
        BigDecimal precoCompra,
        BigDecimal quantidadeCompra,
        BigDecimal estoqueAtual,
        BigDecimal estoqueMinimo,
        String situacaoEstoque,
        boolean preCadastrado,
        boolean ativo,
        LocalDateTime dataCadastro,
        LocalDateTime dataAtualizacao
) {

    public static IngredienteResponse de(Ingrediente ingrediente) {
        return new IngredienteResponse(
                ingrediente.getId(),
                ingrediente.getNome(),
                ingrediente.getUnidadeMedida(),
                ingrediente.getUnidadeMedida().getSigla(),
                ingrediente.getPrecoCompra(),
                ingrediente.getQuantidadeCompra(),
                ingrediente.getEstoqueAtual(),
                ingrediente.getEstoqueMinimo(),
                situacao(ingrediente.getEstoqueAtual(), ingrediente.getEstoqueMinimo()),
                ingrediente.isPreCadastrado(),
                ingrediente.isAtivo(),
                ingrediente.getDataCadastro(),
                ingrediente.getDataAtualizacao());
    }

    static String situacao(BigDecimal atual, BigDecimal minimo) {
        if (atual == null) {
            return minimo == null ? "SEM_CONTROLE" : "ZERADO";
        }
        if (atual.signum() <= 0) {
            return "ZERADO";
        }
        if (minimo != null && atual.compareTo(minimo) <= 0) {
            return "BAIXO";
        }
        return "OK";
    }
}
