package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;

/** Unidade de medida disponível, para preencher listas na interface. */
public record UnidadeMedidaResponse(String codigo, String sigla, String descricao, String grandeza) {

    public static UnidadeMedidaResponse de(UnidadeMedida unidade) {
        return new UnidadeMedidaResponse(
                unidade.name(),
                unidade.getSigla(),
                unidade.getDescricao(),
                unidade.getGrandeza().name());
    }
}
