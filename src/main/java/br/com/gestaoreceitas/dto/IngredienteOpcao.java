package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;

/** Ingrediente disponível para seleção no formulário de receita. */
public record IngredienteOpcao(Long id, String nome, UnidadeMedida unidadeMedida, String unidadeSigla,
                               String grandeza, boolean ativo) {

    public static IngredienteOpcao de(Ingrediente ingrediente) {
        return new IngredienteOpcao(
                ingrediente.getId(),
                ingrediente.getNome(),
                ingrediente.getUnidadeMedida(),
                ingrediente.getUnidadeMedida().getSigla(),
                ingrediente.getUnidadeMedida().getGrandeza().name(),
                ingrediente.isAtivo());
    }
}
