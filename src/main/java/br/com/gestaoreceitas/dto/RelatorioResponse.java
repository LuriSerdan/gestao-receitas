package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Relatório geral de um período.
 *
 * @param inicio  data inicial (inclusive), ou null para "desde o início"
 * @param fim     data final (inclusive), ou null para "até hoje"
 * @param criterio descrição do critério usado no filtro de período
 */
public record RelatorioResponse(
        LocalDate inicio,
        LocalDate fim,
        String criterio,
        long totalReceitas,
        BigDecimal custoTotal,
        BigDecimal custoMedio,
        BigDecimal lucroTotal,
        List<RankingItem> maioresCustos,
        List<RankingItem> maioresLucros,
        List<IndicadorCategoria> categorias,
        List<ReceitaResumoResponse> receitas
) {

    public RelatorioResponse {
        custoTotal = Valores.duasCasas(custoTotal);
        custoMedio = Valores.duasCasas(custoMedio);
        lucroTotal = Valores.duasCasas(lucroTotal);
    }
}
