package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;

/**
 * Item de ranking (maior custo, maior lucro).
 *
 * @param percentual tamanho da barra em relação ao maior valor do ranking (0 a 100)
 */
public record RankingItem(Long receitaId, String nome, String categoriaNome, BigDecimal valor, int percentual) {

    public RankingItem {
        valor = Valores.duasCasas(valor);
    }
}
