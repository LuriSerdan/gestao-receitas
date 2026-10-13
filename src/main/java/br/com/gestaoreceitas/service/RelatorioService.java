package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.ComparativoReceita;
import br.com.gestaoreceitas.dto.DashboardResponse;
import br.com.gestaoreceitas.dto.IndicadorCategoria;
import br.com.gestaoreceitas.dto.RankingItem;
import br.com.gestaoreceitas.dto.ReceitaResumoResponse;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.dto.TotaisCategoria;
import br.com.gestaoreceitas.dto.TotaisReceitas;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

/**
 * Indicadores do dashboard e relatórios gerais.
 *
 * Contagens, somas, agrupamentos, ordenações e limites são feitos no banco
 * (ver ReceitaRepository). Aqui ficam apenas as divisões (médias e margem média),
 * em BigDecimal; o arredondamento para 2 casas acontece nos DTOs de resposta.
 *
 * Terminologia: "custo" é o custo dos ingredientes de uma produção da receita,
 * "preço sugerido" é o preço de venda calculado pela margem e "lucro estimado"
 * é preço sugerido menos custo. Não há registro de vendas, portanto nenhum
 * valor representa faturamento.
 */
@Service
public class RelatorioService {

    public static final String CRITERIO_PERIODO = "O período considera a data de criação das receitas, "
            + "incluindo a data inicial e a data final.";

    static final int TAMANHO_RANKING = 5;
    static final int TAMANHO_COMPOSICAO = 10;
    static final int TAMANHO_RECENTES = 5;

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final ReceitaRepository receitaRepository;
    private final CategoriaRepository categoriaRepository;
    private final IngredienteRepository ingredienteRepository;

    public RelatorioService(ReceitaRepository receitaRepository, CategoriaRepository categoriaRepository,
                            IngredienteRepository ingredienteRepository) {
        this.receitaRepository = receitaRepository;
        this.categoriaRepository = categoriaRepository;
        this.ingredienteRepository = ingredienteRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        TotaisReceitas totais = receitaRepository.totalizar(null, null);

        List<ReceitaResumoResponse> recentes = receitaRepository
                .buscarNoPeriodo(null, null, pagina(TAMANHO_RECENTES, Sort.Order.desc("dataCriacao")))
                .stream().map(ReceitaResumoResponse::de).toList();

        return new DashboardResponse(
                totais.quantidade(),
                ingredienteRepository.countByAtivoTrue(),
                categoriaRepository.count(),
                media(totais.custoTotal(), totais.quantidade()),
                recentes,
                indicadores(receitaRepository.totalizarPorCategoria(null, null), true),
                composicao(null, null),
                ranking(null, null, "custoTotal", Receita::getCustoTotal),
                ranking(null, null, "lucroEstimado", Receita::getLucroEstimado));
    }

    /** Relatório do período informado (datas inclusivas). Datas nulas não limitam o período. */
    @Transactional(readOnly = true)
    public RelatorioResponse gerar(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à data final.");
        }
        LocalDateTime de = inicio == null ? null : inicio.atStartOfDay();
        LocalDateTime ate = fim == null ? null : fim.plusDays(1).atStartOfDay();   // fim inclusivo

        TotaisReceitas totais = receitaRepository.totalizar(de, ate);

        return new RelatorioResponse(
                inicio,
                fim,
                CRITERIO_PERIODO,
                totais.quantidade(),
                totais.custoTotal(),
                media(totais.custoTotal(), totais.quantidade()),
                totais.precoTotal(),
                totais.lucroTotal(),
                margemMedia(totais.lucroTotal(), totais.precoTotal()),
                ranking(de, ate, "custoTotal", Receita::getCustoTotal),
                ranking(de, ate, "lucroEstimado", Receita::getLucroEstimado),
                indicadores(receitaRepository.totalizarPorCategoria(de, ate), false),
                composicao(de, ate),
                receitaRepository.buscarPorPeriodo(de, ate).stream().map(ReceitaResumoResponse::de).toList());
    }

    // ---------- auxiliares ----------

    /** As receitas de maior valor (ordenadas e limitadas no banco), com barra proporcional à primeira. */
    private List<RankingItem> ranking(LocalDateTime de, LocalDateTime ate, String propriedade,
                                      Function<Receita, BigDecimal> valor) {
        List<Receita> maiores = receitaRepository.buscarNoPeriodo(de, ate,
                pagina(TAMANHO_RANKING, Sort.Order.desc(propriedade)));
        if (maiores.isEmpty()) {
            return List.of();
        }
        BigDecimal maior = valor.apply(maiores.get(0));
        return maiores.stream()
                .map(r -> new RankingItem(r.getId(), r.getNome(), r.getCategoria().getNome(), valor.apply(r),
                        percentual(valor.apply(r), maior)))
                .toList();
    }

    /** Receitas de maior preço sugerido, com a divisão custo + lucro. */
    private List<ComparativoReceita> composicao(LocalDateTime de, LocalDateTime ate) {
        return receitaRepository.buscarNoPeriodo(de, ate,
                        pagina(TAMANHO_COMPOSICAO, Sort.Order.desc("precoVendaSugerido")))
                .stream()
                .map(r -> new ComparativoReceita(r.getId(), r.getNome(), r.getCustoTotal(), r.getLucroEstimado(),
                        r.getPrecoVendaSugerido()))
                .toList();
    }

    private static List<IndicadorCategoria> indicadores(List<TotaisCategoria> totais, boolean incluirVazias) {
        return totais.stream()
                .filter(t -> incluirVazias || t.quantidade() > 0)
                .map(t -> new IndicadorCategoria(t.categoriaId(), t.nome(), t.quantidade(), t.custoTotal(),
                        media(t.custoTotal(), t.quantidade()), t.lucroTotal()))
                .toList();
    }

    /** Primeira página com a ordenação pedida e, em caso de empate, pelo nome. */
    private static Pageable pagina(int tamanho, Sort.Order ordem) {
        return PageRequest.of(0, tamanho, Sort.by(ordem, Sort.Order.asc("nome"), Sort.Order.asc("id")));
    }

    static BigDecimal media(BigDecimal soma, long quantidade) {
        if (quantidade <= 0) {
            return BigDecimal.ZERO;
        }
        return soma.divide(BigDecimal.valueOf(quantidade), CalculoCustoService.ESCALA, RoundingMode.HALF_UP);
    }

    /** Margem média ponderada sobre o preço: lucro total / preço total x 100. */
    static BigDecimal margemMedia(BigDecimal lucroTotal, BigDecimal precoTotal) {
        if (precoTotal.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return lucroTotal.multiply(CEM).divide(precoTotal, CalculoCustoService.ESCALA, RoundingMode.HALF_UP);
    }

    static int percentual(BigDecimal valor, BigDecimal maior) {
        if (maior.signum() <= 0 || valor.signum() <= 0) {
            return 0;
        }
        return valor.multiply(CEM).divide(maior, 0, RoundingMode.HALF_UP).intValue();
    }
}
