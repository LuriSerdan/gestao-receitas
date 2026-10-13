package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;
import java.util.List;

/** Indicadores da página inicial, todos obtidos do banco. */
public record DashboardResponse(
        long totalReceitas,
        long totalIngredientes,
        long totalCategorias,
        BigDecimal custoMedio,
        List<ReceitaResumoResponse> recentes,
        List<IndicadorCategoria> receitasPorCategoria,
        List<ComparativoReceita> composicaoPreco,
        List<RankingItem> maioresCustos,
        List<RankingItem> maioresLucros
) {

    public DashboardResponse {
        custoMedio = Valores.duasCasas(custoMedio);
    }
}
