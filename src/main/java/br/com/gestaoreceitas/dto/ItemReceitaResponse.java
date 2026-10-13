package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;

/** Ingrediente de uma receita, com o custo da quantidade usada (2 casas). */
public record ItemReceitaResponse(
        Long id,
        Long ingredienteId,
        String ingredienteNome,
        boolean ingredienteAtivo,
        BigDecimal quantidade,
        UnidadeMedida unidadeMedida,
        String unidadeSigla,
        BigDecimal custo
) {

    public static ItemReceitaResponse de(ReceitaIngrediente item) {
        Ingrediente ingrediente = item.getIngrediente();
        return new ItemReceitaResponse(
                item.getId(),
                ingrediente.getId(),
                ingrediente.getNome(),
                ingrediente.isAtivo(),
                item.getQuantidade(),
                item.getUnidadeMedida(),
                item.getUnidadeMedida().getSigla(),
                Valores.duasCasas(item.getCusto()));
    }
}
