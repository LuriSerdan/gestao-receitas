package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.DashboardResponse;
import br.com.gestaoreceitas.dto.IndicadorCategoria;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.dto.TotaisCategoria;
import br.com.gestaoreceitas.dto.TotaisReceitas;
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
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testes unitários (Mockito) do RelatorioService. A agregação e a ordenação
 * são feitas pelo banco; aqui verificamos médias, margem média, percentuais
 * das barras, filtro de categorias vazias e as datas enviadas às consultas.
 */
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

    private Receita lasanha;
    private Receita nhoque;
    private List<TotaisCategoria> porCategoria;

    @BeforeEach
    void preparar() {
        Categoria massas = comId(new Categoria("Massas", null), 1L);
        lasanha = receita(10L, "Lasanha", massas, "40.00", "60.00");    // preço 100, lucro 60
        nhoque = receita(11L, "Nhoque", massas, "20.00", "30.00");      // preço 50, lucro 30
        porCategoria = List.of(
                new TotaisCategoria(1L, "Massas", 2L, bd("60.00"), bd("90.00")),
                new TotaisCategoria(2L, "Bebidas", 0L, null, null));
    }

    @Test
    void relatorioCalculaMediasEMargemMediaAPartirDosTotaisDoBanco() {
        when(receitaRepository.totalizar(any(), any()))
                .thenReturn(new TotaisReceitas(2L, bd("60.00"), bd("150.00"), bd("90.00")));
        when(receitaRepository.totalizarPorCategoria(any(), any())).thenReturn(porCategoria);
        when(receitaRepository.buscarNoPeriodo(any(), any(), any(Pageable.class))).thenReturn(List.of(lasanha, nhoque));
        when(receitaRepository.buscarPorPeriodo(any(), any())).thenReturn(List.of(lasanha, nhoque));

        RelatorioResponse relatorio = relatorioService.gerar(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 12));

        assertThat(relatorio.totalReceitas()).isEqualTo(2);
        assertThat(relatorio.custoTotal()).isEqualByComparingTo("60.00");
        assertThat(relatorio.custoMedio()).isEqualByComparingTo("30.00");
        assertThat(relatorio.precoTotal()).isEqualByComparingTo("150.00");
        assertThat(relatorio.lucroTotal()).isEqualByComparingTo("90.00");
        assertThat(relatorio.margemMedia()).isEqualByComparingTo("60.00");   // 90 / 150

        // ranking com barra proporcional ao primeiro colocado
        assertThat(relatorio.maioresCustos()).extracting(r -> r.nome()).containsExactly("Lasanha", "Nhoque");
        assertThat(relatorio.maioresCustos().get(0).percentual()).isEqualTo(100);
        assertThat(relatorio.maioresCustos().get(1).percentual()).isEqualTo(50);

        // no relatório, categorias sem receitas no período não aparecem
        assertThat(relatorio.categorias()).extracting(IndicadorCategoria::nome).containsExactly("Massas");
        assertThat(relatorio.categorias().get(0).custoMedio()).isEqualByComparingTo("30.00");
        assertThat(relatorio.categorias().get(0).lucroTotal()).isEqualByComparingTo("90.00");

        assertThat(relatorio.composicaoPreco().get(0).precoVendaSugerido()).isEqualByComparingTo("100.00");
        assertThat(relatorio.receitas()).hasSize(2);
    }

    @Test
    void datasSaoInclusivasPelaDataDeCriacao() {
        when(receitaRepository.totalizar(any(), any())).thenReturn(new TotaisReceitas(0L, null, null, null));

        relatorioService.gerar(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 12));

        // data final inclusiva: busca até o início do dia seguinte
        verify(receitaRepository).totalizar(LocalDateTime.of(2026, 10, 1, 0, 0), LocalDateTime.of(2026, 10, 13, 0, 0));
        verify(receitaRepository).totalizarPorCategoria(
                LocalDateTime.of(2026, 10, 1, 0, 0), LocalDateTime.of(2026, 10, 13, 0, 0));
    }

    @Test
    void semReceitasNaoDividePorZero() {
        when(receitaRepository.totalizar(isNull(), isNull())).thenReturn(new TotaisReceitas(0L, null, null, null));

        RelatorioResponse relatorio = relatorioService.gerar(null, null);

        assertThat(relatorio.totalReceitas()).isZero();
        assertThat(relatorio.custoMedio()).isEqualByComparingTo("0");
        assertThat(relatorio.margemMedia()).isEqualByComparingTo("0");
        assertThat(relatorio.maioresCustos()).isEmpty();
    }

    @Test
    void dataInicialDepoisDaFinalERejeitada() {
        assertThatThrownBy(() -> relatorioService.gerar(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(receitaRepository);
    }

    @Test
    void dashboardMantemCategoriasVaziasNoGrafico() {
        when(receitaRepository.totalizar(isNull(), isNull()))
                .thenReturn(new TotaisReceitas(2L, bd("60.00"), bd("150.00"), bd("90.00")));
        when(receitaRepository.totalizarPorCategoria(isNull(), isNull())).thenReturn(porCategoria);
        when(receitaRepository.buscarNoPeriodo(isNull(), isNull(), any(Pageable.class))).thenReturn(List.of(lasanha));
        when(categoriaRepository.count()).thenReturn(7L);
        when(ingredienteRepository.countByAtivoTrue()).thenReturn(18L);

        DashboardResponse dashboard = relatorioService.dashboard();

        assertThat(dashboard.totalReceitas()).isEqualTo(2);
        assertThat(dashboard.totalCategorias()).isEqualTo(7);
        assertThat(dashboard.totalIngredientes()).isEqualTo(18);
        assertThat(dashboard.custoMedio()).isEqualByComparingTo("30.00");
        assertThat(dashboard.receitasPorCategoria()).extracting(IndicadorCategoria::nome)
                .containsExactly("Massas", "Bebidas");
        assertThat(dashboard.receitasPorCategoria().get(1).custoMedio()).isEqualByComparingTo("0");
    }

    @Test
    void rankingsPedemOrdenacaoELimiteAoBanco() {
        when(receitaRepository.totalizar(isNull(), isNull())).thenReturn(new TotaisReceitas(0L, null, null, null));

        relatorioService.gerar(null, null);

        verify(receitaRepository).buscarNoPeriodo(isNull(), isNull(),
                eq(paginaOrdenadaPor("custoTotal", RelatorioService.TAMANHO_RANKING)));
        verify(receitaRepository).buscarNoPeriodo(isNull(), isNull(),
                eq(paginaOrdenadaPor("lucroEstimado", RelatorioService.TAMANHO_RANKING)));
        verify(receitaRepository).buscarNoPeriodo(isNull(), isNull(),
                eq(paginaOrdenadaPor("precoVendaSugerido", RelatorioService.TAMANHO_COMPOSICAO)));
    }

    private static Pageable paginaOrdenadaPor(String propriedade, int tamanho) {
        return org.springframework.data.domain.PageRequest.of(0, tamanho,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Order.desc(propriedade),
                        org.springframework.data.domain.Sort.Order.asc("nome"),
                        org.springframework.data.domain.Sort.Order.asc("id")));
    }

    private Receita receita(Long id, String nome, Categoria categoria, String custo, String lucro) {
        Receita receita = comId(new Receita(nome, categoria, 4, new BigDecimal("60")), id);
        receita.setCustoTotal(bd(custo));
        receita.setLucroEstimado(bd(lucro));
        receita.setPrecoVendaSugerido(bd(custo).add(bd(lucro)));
        receita.setCustoPorPorcao(bd(custo).divide(BigDecimal.valueOf(4)));
        return receita;
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }
}
