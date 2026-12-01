package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Faturamento real de um período (valores com 2 casas).
 *
 * @param margemReal lucro / faturamento x 100 (null sem vendas)
 * @param porDia     totais por dia de venda, do mais antigo ao mais recente
 * @param porReceita totais por receita, do maior faturamento ao menor
 */
public record ResumoVendasResponse(
        LocalDate inicio,
        LocalDate fim,
        long quantidadeVendas,
        long porcoesVendidas,
        BigDecimal faturamento,
        BigDecimal custo,
        BigDecimal lucro,
        BigDecimal margemReal,
        List<Dia> porDia,
        List<PorReceita> porReceita,
        List<VendaResponse> vendas
) {

    public record Dia(LocalDate data, BigDecimal faturamento, BigDecimal lucro) {
    }

    public record PorReceita(Long receitaId, String receitaNome, long porcoes, BigDecimal faturamento,
                             BigDecimal lucro) {
    }
}
