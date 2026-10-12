package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Dados de saída de um ingrediente. */
public record IngredienteResponse(
        Long id,
        String nome,
        UnidadeMedida unidadeMedida,
        String unidadeSigla,
        BigDecimal precoCompra,
        BigDecimal quantidadeCompra,
        BigDecimal estoqueAtual,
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
                ingrediente.isPreCadastrado(),
                ingrediente.isAtivo(),
                ingrediente.getDataCadastro(),
                ingrediente.getDataAtualizacao());
    }
}
