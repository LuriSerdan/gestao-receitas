package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.IndicadorCategoria;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.dto.TotaisReceitas;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Relatórios com registros realmente gravados no banco (H2), incluindo as
 * consultas agregadas (COUNT, SUM, GROUP BY) e os filtros por período.
 *
 * Receitas usadas (custo / preço sugerido / lucro):
 * - Lasanha   (Massas) 10/01/2025 00:00  ->  40,00 / 100,00 / 60,00
 * - Nhoque    (Massas) 15/02/2025 23:30  ->  20,00 /  50,00 / 30,00
 * - Pudim     (Doces)  20/03/2025 12:00  ->  15,00 /  25,00 / 10,00
 * - Limonada  (Bebidas) 01/04/2025 08:00 ->   5,00 /  20,00 / 15,00
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RelatorioIntegracaoTest {

    @Autowired
    private RelatorioService relatorioService;

    @Autowired
    private ReceitaRepository receitaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void gravarReceitas() {
        Categoria massas = categoriaRepository.save(new Categoria("Rel Massas", null));
        Categoria doces = categoriaRepository.save(new Categoria("Rel Doces", null));
        Categoria bebidas = categoriaRepository.save(new Categoria("Rel Bebidas", null));
        categoriaRepository.save(new Categoria("Rel Vazia", null));

        gravar("Lasanha", massas, LocalDateTime.of(2025, 1, 10, 0, 0), "40.00", "100.00");
        gravar("Nhoque", massas, LocalDateTime.of(2025, 2, 15, 23, 30), "20.00", "50.00");
        gravar("Pudim", doces, LocalDateTime.of(2025, 3, 20, 12, 0), "15.00", "25.00");
        gravar("Limonada", bebidas, LocalDateTime.of(2025, 4, 1, 8, 0), "5.00", "20.00");

        entityManager.flush();
        entityManager.clear();   // as consultas seguintes leem do banco, não da memória
    }

    @Test
    void consultaAgregadaSomaContaNoBanco() {
        TotaisReceitas totais = receitaRepository.totalizar(
                LocalDateTime.of(2025, 1, 1, 0, 0), LocalDateTime.of(2025, 5, 1, 0, 0));

        assertThat(totais.quantidade()).isEqualTo(4);
        assertThat(totais.custoTotal()).isEqualByComparingTo("80.00");
        assertThat(totais.precoTotal()).isEqualByComparingTo("195.00");
        assertThat(totais.lucroTotal()).isEqualByComparingTo("115.00");
    }

    @Test
    void periodoCompletoDe2025() {
        RelatorioResponse relatorio = relatorioService.gerar(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));

        assertThat(relatorio.totalReceitas()).isEqualTo(4);
        assertThat(relatorio.custoTotal()).isEqualByComparingTo("80.00");
        assertThat(relatorio.custoMedio()).isEqualByComparingTo("20.00");
        assertThat(relatorio.precoTotal()).isEqualByComparingTo("195.00");
        assertThat(relatorio.lucroTotal()).isEqualByComparingTo("115.00");
        assertThat(relatorio.margemMedia()).isEqualByComparingTo("58.97");   // 115 / 195

        assertThat(relatorio.maioresCustos()).extracting(r -> r.nome())
                .containsExactly("Lasanha", "Nhoque", "Pudim", "Limonada");
        assertThat(relatorio.maioresLucros()).extracting(r -> r.nome())
                .containsExactly("Lasanha", "Nhoque", "Limonada", "Pudim");
        assertThat(relatorio.composicaoPreco()).extracting(c -> c.nome())
                .containsExactly("Lasanha", "Nhoque", "Pudim", "Limonada");

        // tabela das receitas: mais recentes primeiro
        assertThat(relatorio.receitas()).extracting(r -> r.nome())
                .containsExactly("Limonada", "Pudim", "Nhoque", "Lasanha");
    }

    @Test
    void agrupamentoPorCategoria() {
        RelatorioResponse relatorio = relatorioService.gerar(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));

        // categorias com mais receitas primeiro; empates em ordem alfabética; sem a categoria vazia
        assertThat(relatorio.categorias()).extracting(IndicadorCategoria::nome)
                .containsExactly("Rel Massas", "Rel Bebidas", "Rel Doces");

        IndicadorCategoria massas = relatorio.categorias().get(0);
        assertThat(massas.quantidade()).isEqualTo(2);
        assertThat(massas.custoTotal()).isEqualByComparingTo("60.00");
        assertThat(massas.custoMedio()).isEqualByComparingTo("30.00");
        assertThat(massas.lucroTotal()).isEqualByComparingTo("90.00");
    }

    @Test
    void dataInicialEFinalSaoInclusivas() {
        // Lasanha foi criada exatamente à 00:00 de 10/01 e Nhoque às 23:30 de 15/02
        RelatorioResponse relatorio = relatorioService.gerar(LocalDate.of(2025, 1, 10), LocalDate.of(2025, 2, 15));

        assertThat(relatorio.receitas()).extracting(r -> r.nome()).containsExactlyInAnyOrder("Lasanha", "Nhoque");
        assertThat(relatorio.custoTotal()).isEqualByComparingTo("60.00");
    }

    @Test
    void filtroExcluiReceitasForaDoPeriodo() {
        RelatorioResponse marco = relatorioService.gerar(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 31));
        assertThat(marco.receitas()).extracting(r -> r.nome()).containsExactly("Pudim");
        assertThat(marco.categorias()).extracting(IndicadorCategoria::nome).containsExactly("Rel Doces");

        RelatorioResponse diaSeguinte = relatorioService.gerar(LocalDate.of(2025, 2, 16), LocalDate.of(2025, 3, 19));
        assertThat(diaSeguinte.totalReceitas()).isZero();
        assertThat(diaSeguinte.custoMedio()).isEqualByComparingTo("0");
        assertThat(diaSeguinte.maioresCustos()).isEmpty();
    }

    @Test
    void somenteDataInicialOuSomenteDataFinal() {
        RelatorioResponse desdeMarco = relatorioService.gerar(LocalDate.of(2025, 3, 1), null);
        assertThat(desdeMarco.receitas()).extracting(r -> r.nome()).contains("Pudim", "Limonada")
                .doesNotContain("Lasanha", "Nhoque");

        RelatorioResponse ateJaneiro = relatorioService.gerar(null, LocalDate.of(2025, 1, 31));
        assertThat(ateJaneiro.receitas()).extracting(r -> r.nome()).contains("Lasanha")
                .doesNotContain("Nhoque", "Pudim", "Limonada");
    }

    @Test
    void dashboardIncluiCategoriaSemReceitas() {
        var dashboard = relatorioService.dashboard();

        assertThat(dashboard.receitasPorCategoria())
                .filteredOn(c -> c.nome().equals("Rel Vazia"))
                .singleElement()
                .satisfies(c -> assertThat(c.quantidade()).isZero());
        assertThat(dashboard.totalReceitas()).isGreaterThanOrEqualTo(4);
    }

    @Test
    @WithMockUser
    void apiDeRelatoriosComFiltro() throws Exception {
        mvc.perform(get("/api/relatorios").param("inicio", "2025-01-01").param("fim", "2025-02-28"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(2))
                .andExpect(jsonPath("$.custoTotal").value(60.00))
                .andExpect(jsonPath("$.custoMedio").value(30.00))
                .andExpect(jsonPath("$.precoTotal").value(150.00))
                .andExpect(jsonPath("$.lucroTotal").value(90.00))
                .andExpect(jsonPath("$.margemMedia").value(60.00))
                .andExpect(jsonPath("$.maioresCustos[0].nome").value("Lasanha"))
                .andExpect(jsonPath("$.categorias[0].nome").value("Rel Massas"));

        mvc.perform(get("/api/relatorios").param("inicio", "data-invalida"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void paginaDeRelatoriosComFiltro() throws Exception {
        mvc.perform(get("/relatorios").param("inicio", "2025-03-01").param("fim", "2025-03-31"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("Pudim")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Lasanha"))))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.containsString("não faturamento")));
    }

    /** Grava uma receita com data de criação e valores definidos (preço = custo + lucro). */
    private void gravar(String nome, Categoria categoria, LocalDateTime criadaEm, String custo, String preco) {
        BigDecimal custoTotal = new BigDecimal(custo);
        BigDecimal precoSugerido = new BigDecimal(preco);
        Receita receita = new Receita(nome, categoria, 1, new BigDecimal("50"));
        receita.setCustoTotal(custoTotal);
        receita.setCustoPorPorcao(custoTotal);
        receita.setPrecoVendaSugerido(precoSugerido);
        receita.setLucroEstimado(precoSugerido.subtract(custoTotal));
        ReflectionTestUtils.setField(receita, "dataCriacao", criadaEm);   // @PrePersist mantém a data definida
        receitaRepository.save(receita);
    }
}
