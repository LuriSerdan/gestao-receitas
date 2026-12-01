package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;

/**
 * Ingrediente de uma receita, com o custo da quantidade usada (2 casas).
 *
 * Quando o item usa medida caseira, quantidade é o número de medidas (ex.: 2),
 * medidaNome é o nome da medida (ex.: "xícara (chá)") e quantidadeEquivalente
 * é a quantidade na unidadeMedida (ex.: 240 g). Sem medida, as duas quantidades são iguais.
 */
public record ItemReceitaResponse(
        Long id,
        Long ingredienteId,
        String ingredienteNome,
        boolean ingredienteAtivo,
        BigDecimal quantidade,
        UnidadeMedida unidadeMedida,
        String unidadeSigla,
        Long medidaId,
        String medidaNome,
        BigDecimal quantidadeEquivalente,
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
                item.getMedida() != null ? item.getMedida().getId() : null,
                item.getMedida() != null ? item.getMedida().getNome() : null,
                item.getQuantidadeEquivalente(),
                Valores.duasCasas(item.getCusto()));
    }
}
