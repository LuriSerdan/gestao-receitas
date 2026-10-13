package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.DashboardResponse;
import br.com.gestaoreceitas.dto.IndicadorCategoria;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) dos indicadores do dashboard e dos relatórios. */
@ExtendWith(MockitoExtension.class)
class RelatorioServiceTest {

    @Mock
    private ReceitaRepository receitaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private IngredienteRepository ingredienteRepository;

    @InjectMocks
    private RelatorioService relatorioService;

    private Categoria massas;
    private Categoria doces;
    private Categoria bebidas;
    private List<Receita> receitas;

    @BeforeEach
    void preparar() {
        massas = comId(new Categoria("Massas", null), 1L);
        doces = comId(new Categoria("Bolos e doces", null), 2L);
        bebidas = comId(new Categoria("Bebidas", null), 3L);

        receitas = List.of(
                receita(10L, "Lasanha", massas, "40.00", "30.00"),
                receita(11L, "Nhoque", massas, "20.00", "10.00"),
                receita(12L, "Bolo", doces, "15.00", "35.00"));
    }

    @Test
    void dashboardCalculaTotaisMediasERankings() {
        when(receitaRepository.buscarPorPeriodo(null, null)).thenReturn(receitas);
        when(categoriaRepository.findAllByOrderByNomeAsc()).thenReturn(List.of(bebidas, doces, massas));
        when(ingredienteRepository.countByAtivoTrue()).thenReturn(18L);

        DashboardResponse dashboard = relatorioService.dashboard();

        assertThat(dashboard.totalReceitas()).isEqualTo(3);
        assertThat(dashboard.totalIngredientes()).isEqualTo(18);
        assertThat(dashboard.totalCategorias()).isEqualTo(3);
        assertThat(dashboard.custoMedio()).isEqualByComparingTo("25.00");   // (40 + 20 + 15) / 3

        assertThat(dashboard.maioresCustos()).extracting(r -> r.nome()).containsExactly("Lasanha", "Nhoque", "Bolo");
        assertThat(dashboard.maioresCustos().get(0).percentual()).isEqualTo(100);
        assertThat(dashboard.maioresCustos().get(1).percentual()).isEqualTo(50);
        assertThat(dashboard.maioresLucros()).extracting(r -> r.nome()).containsExactly("Bolo", "Lasanha", "Nhoque");

        // o gráfico de categorias inclui categorias sem receitas
        assertThat(dashboard.receitasPorCategoria())
                .extracting(IndicadorCategoria::nome, IndicadorCategoria::quantidade)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Bebidas", 0L),
                        org.assertj.core.groups.Tuple.tuple("Bolos e doces", 1L),
                        org.assertj.core.groups.Tuple.tuple("Massas", 2L));
        assertThat(dashboard.comparativoCustos()).hasSize(3);
    }

    @Test
    void dashboardSemReceitasNaoDividePorZero() {
        when(receitaRepository.buscarPorPeriodo(null, null)).thenReturn(List.of());
        when(categoriaRepository.findAllByOrderByNomeAsc()).thenReturn(List.of(massas));

        DashboardResponse dashboard = relatorioService.dashboard();

        assertThat(dashboard.totalReceitas()).isZero();
        assertThat(dashboard.custoMedio()).isEqualByComparingTo("0");
        assertThat(dashboard.maioresCustos()).isEmpty();
    }

    @Test
    void relatorioUsaDatasInclusivasPelaDataDeCriacao() {
        when(receitaRepository.buscarPorPeriodo(any(), any())).thenReturn(receitas);
        when(categoriaRepository.findAllByOrderByNomeAsc()).thenReturn(List.of(bebidas, doces, massas));

        RelatorioResponse relatorio = relatorioService.gerar(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 12));

        // fim inclusivo: busca até o início do dia seguinte
        verify(receitaRepository).buscarPorPeriodo(
                LocalDateTime.of(2026, 10, 1, 0, 0), LocalDateTime.of(2026, 10, 13, 0, 0));
        assertThat(relatorio.totalReceitas()).isEqualTo(3);
        assertThat(relatorio.custoTotal()).isEqualByComparingTo("75.00");
        assertThat(relatorio.custoMedio()).isEqualByComparingTo("25.00");
        assertThat(relatorio.lucroTotal()).isEqualByComparingTo("75.00");
        assertThat(relatorio.criterio()).contains("data de criação");

        // categorias ordenadas pela quantidade de receitas, sem as vazias
        assertThat(relatorio.categorias()).extracting(IndicadorCategoria::nome).containsExactly("Massas", "Bolos e doces");
        assertThat(relatorio.categorias().get(0).custoTotal()).isEqualByComparingTo("60.00");
        assertThat(relatorio.categorias().get(0).custoMedio()).isEqualByComparingTo("30.00");
    }

    @Test
    void dataInicialDepoisDaFinalERejeitada() {
        assertThatThrownBy(() -> relatorioService.gerar(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(receitaRepository);
    }

    @Test
    void semDatasConsideraTodoOPeriodo() {
        when(receitaRepository.buscarPorPeriodo(null, null)).thenReturn(List.of());
        when(categoriaRepository.findAllByOrderByNomeAsc()).thenReturn(List.of());

        RelatorioResponse relatorio = relatorioService.gerar(null, null);

        assertThat(relatorio.totalReceitas()).isZero();
        assertThat(relatorio.custoMedio()).isEqualByComparingTo("0");
    }

    private Receita receita(Long id, String nome, Categoria categoria, String custo, String lucro) {
        Receita receita = comId(new Receita(nome, categoria, 4, new BigDecimal("30")), id);
        receita.setCustoTotal(new BigDecimal(custo));
        receita.setLucroEstimado(new BigDecimal(lucro));
        receita.setPrecoVendaSugerido(new BigDecimal(custo).add(new BigDecimal(lucro)));
        receita.setCustoPorPorcao(new BigDecimal(custo).divide(BigDecimal.valueOf(4)));
        return receita;
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }
}
