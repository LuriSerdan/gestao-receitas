package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.ComparativoReceita;
import br.com.gestaoreceitas.dto.DashboardResponse;
import br.com.gestaoreceitas.dto.IndicadorCategoria;
import br.com.gestaoreceitas.dto.RankingItem;
import br.com.gestaoreceitas.dto.ReceitaResumoResponse;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Indicadores do dashboard e relatórios gerais.
 *
 * Todos os números vêm das receitas gravadas no banco. Somas e médias usam
 * BigDecimal; o arredondamento para 2 casas é feito nos DTOs de resposta.
 */
@Service
public class RelatorioService {

    public static final String CRITERIO_PERIODO = "O período considera a data de criação das receitas, "
            + "incluindo a data inicial e a data final.";

    private static final int TAMANHO_RANKING = 5;
    private static final int TAMANHO_COMPARATIVO = 10;
    private static final int TAMANHO_RECENTES = 5;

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
        List<Receita> receitas = receitaRepository.buscarPorPeriodo(null, null);
        List<Categoria> categorias = categoriaRepository.findAllByOrderByNomeAsc();

        List<ComparativoReceita> comparativo = receitas.stream()
                .sorted(Comparator.comparing(Receita::getCustoTotal).reversed())
                .limit(TAMANHO_COMPARATIVO)
                .map(r -> new ComparativoReceita(r.getNome(), r.getCustoTotal(), r.getPrecoVendaSugerido(),
                        r.getLucroEstimado()))
                .toList();

        return new DashboardResponse(
                receitas.size(),
                ingredienteRepository.countByAtivoTrue(),
                categorias.size(),
                media(receitas, Receita::getCustoTotal),
                receitas.stream().limit(TAMANHO_RECENTES).map(ReceitaResumoResponse::de).toList(),
                porCategoria(receitas, categorias, true),
                comparativo,
                ranking(receitas, Receita::getCustoTotal),
                ranking(receitas, Receita::getLucroEstimado));
    }

    /**
     * Relatório do período informado (datas inclusivas). Datas nulas não limitam o período.
     */
    @Transactional(readOnly = true)
    public RelatorioResponse gerar(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à data final.");
        }
        LocalDateTime de = inicio == null ? null : inicio.atStartOfDay();
        LocalDateTime ate = fim == null ? null : fim.plusDays(1).atStartOfDay();   // fim inclusivo

        List<Receita> receitas = receitaRepository.buscarPorPeriodo(de, ate);
        List<Categoria> categorias = categoriaRepository.findAllByOrderByNomeAsc();

        List<IndicadorCategoria> porCategoria = porCategoria(receitas, categorias, false).stream()
                .sorted(Comparator.comparingLong(IndicadorCategoria::quantidade).reversed()
                        .thenComparing(IndicadorCategoria::nome))
                .toList();

        return new RelatorioResponse(
                inicio,
                fim,
                CRITERIO_PERIODO,
                receitas.size(),
                soma(receitas, Receita::getCustoTotal),
                media(receitas, Receita::getCustoTotal),
                soma(receitas, Receita::getLucroEstimado),
                ranking(receitas, Receita::getCustoTotal),
                ranking(receitas, Receita::getLucroEstimado),
                porCategoria,
                receitas.stream().map(ReceitaResumoResponse::de).toList());
    }

    // ---------- cálculos auxiliares ----------

    static BigDecimal soma(List<Receita> receitas, Function<Receita, BigDecimal> valor) {
        return receitas.stream().map(valor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal media(List<Receita> receitas, Function<Receita, BigDecimal> valor) {
        if (receitas.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return soma(receitas, valor).divide(BigDecimal.valueOf(receitas.size()), CalculoCustoService.ESCALA,
                RoundingMode.HALF_UP);
    }

    /** Os maiores valores, com o tamanho da barra proporcional ao primeiro colocado. */
    static List<RankingItem> ranking(List<Receita> receitas, Function<Receita, BigDecimal> valor) {
        List<Receita> ordenadas = receitas.stream()
                .sorted(Comparator.comparing(valor).reversed())
                .limit(TAMANHO_RANKING)
                .toList();
        if (ordenadas.isEmpty()) {
            return List.of();
        }
        BigDecimal maior = valor.apply(ordenadas.get(0));
        return ordenadas.stream()
                .map(r -> new RankingItem(r.getId(), r.getNome(), r.getCategoria().getNome(), valor.apply(r),
                        percentual(valor.apply(r), maior)))
                .toList();
    }

    static int percentual(BigDecimal valor, BigDecimal maior) {
        if (maior.signum() <= 0 || valor.signum() <= 0) {
            return 0;
        }
        return valor.multiply(BigDecimal.valueOf(100)).divide(maior, 0, RoundingMode.HALF_UP).intValue();
    }

    /** Quantidade, custo total e custo médio por categoria. */
    static List<IndicadorCategoria> porCategoria(List<Receita> receitas, List<Categoria> categorias,
                                                 boolean incluirVazias) {
        Map<Long, List<Receita>> agrupadas = new LinkedHashMap<>();
        categorias.forEach(c -> agrupadas.put(c.getId(), new java.util.ArrayList<>()));
        receitas.forEach(r -> agrupadas.computeIfAbsent(r.getCategoria().getId(), id -> new java.util.ArrayList<>())
                .add(r));

        Map<Long, String> nomes = new LinkedHashMap<>();
        categorias.forEach(c -> nomes.put(c.getId(), c.getNome()));
        receitas.forEach(r -> nomes.putIfAbsent(r.getCategoria().getId(), r.getCategoria().getNome()));

        return agrupadas.entrySet().stream()
                .filter(e -> incluirVazias || !e.getValue().isEmpty())
                .map(e -> new IndicadorCategoria(e.getKey(), nomes.get(e.getKey()), e.getValue().size(),
                        soma(e.getValue(), Receita::getCustoTotal), media(e.getValue(), Receita::getCustoTotal)))
                .toList();
    }
}
