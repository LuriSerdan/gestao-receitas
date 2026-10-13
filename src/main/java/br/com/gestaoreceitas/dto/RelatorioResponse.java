package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Relatório geral de um período.
 *
 * Os valores financeiros são estimativas para UMA produção de cada receita:
 * o sistema não registra vendas, portanto nada aqui é faturamento.
 *
 * @param inicio       data inicial (inclusive), ou null para "desde o início"
 * @param fim          data final (inclusive), ou null para "sem limite"
 * @param criterio     descrição do critério usado no filtro de período
 * @param custoTotal   soma dos custos das receitas
 * @param custoMedio   custo médio por receita
 * @param precoTotal   soma dos preços de venda sugeridos
 * @param lucroTotal   soma dos lucros estimados
 * @param margemMedia  lucro total / preço total x 100 (margem média ponderada sobre o preço)
 */
public record RelatorioResponse(
        LocalDate inicio,
        LocalDate fim,
        String criterio,
        long totalReceitas,
        BigDecimal custoTotal,
        BigDecimal custoMedio,
        BigDecimal precoTotal,
        BigDecimal lucroTotal,
        BigDecimal margemMedia,
        List<RankingItem> maioresCustos,
        List<RankingItem> maioresLucros,
        List<IndicadorCategoria> categorias,
        List<ComparativoReceita> composicaoPreco,
        List<ReceitaResumoResponse> receitas
) {

    public RelatorioResponse {
        custoTotal = Valores.duasCasas(custoTotal);
        custoMedio = Valores.duasCasas(custoMedio);
        precoTotal = Valores.duasCasas(precoTotal);
        lucroTotal = Valores.duasCasas(lucroTotal);
        margemMedia = Valores.duasCasas(margemMedia);
    }
}
