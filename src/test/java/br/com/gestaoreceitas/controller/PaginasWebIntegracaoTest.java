package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.ItemReceitaRequest;
import br.com.gestaoreceitas.dto.ReceitaRequest;
import br.com.gestaoreceitas.dto.RelatorioResponse;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.service.ReceitaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Testes das páginas Thymeleaf: as páginas são renderizadas de verdade,
 * então erros de template também são detectados aqui.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "Maria Teste")
class PaginasWebIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private ReceitaService receitaService;

    // ---------- renderização e autenticação ----------

    @ParameterizedTest(name = "{0} carrega")
    @ValueSource(strings = {"/", "/receitas", "/receitas/nova", "/ingredientes", "/ingredientes/novo",
            "/categorias", "/categorias/nova", "/relatorios"})
    void paginasCarregamComMenuEUsuario(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestão de Receitas")))
                .andExpect(content().string(containsString("Maria Teste")))
                .andExpect(content().string(containsString("MT")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    @WithAnonymousUser
    void paginasExigemLogin() throws Exception {
        mvc.perform(get("/receitas")).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/relatorios")).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void paginasComReceitaCadastrada() throws Exception {
        Receita receita = criarReceita("Bolo de cenoura");

        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Bolo de cenoura")))
                .andExpect(content().string(containsString("grafico-categorias")));
        mvc.perform(get("/receitas")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Bolo de cenoura")));
        mvc.perform(get("/receitas/{id}/editar", receita.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Resumo financeiro")));
        mvc.perform(get("/relatorios")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Bolo de cenoura")));
    }

    // ---------- receitas ----------

    @Test
    void cadastraReceitaPeloFormularioEMostraOResumoFinanceiro() throws Exception {
        MvcResult resultado = mvc.perform(post("/receitas").with(csrf())
                        .param("nome", "Pão caseiro")
                        .param("categoriaId", String.valueOf(categoriaId("Pratos principais")))
                        .param("porcoes", "4")
                        .param("margemLucro", "30")
                        .param("modoPreparo", "Sove e asse.")
                        .param("itens[0].ingredienteId", String.valueOf(ingredienteId("Farinha de trigo")))
                        .param("itens[0].quantidade", "250")
                        .param("itens[0].unidadeMedida", "G"))
                .andExpect(redirectedUrlPattern("/receitas/*"))
                .andExpect(flash().attributeExists("sucesso"))
                .andReturn();

        // farinha R$ 5,50/kg x 250 g = R$ 1,375 -> preço = 1,375 / 0,70 = 1,9643
        mvc.perform(get(resultado.getResponse().getRedirectedUrl()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pão caseiro")))
                .andExpect(content().string(containsString("Custo total")))
                .andExpect(content().string(containsString("Custo por porção")))
                .andExpect(content().string(containsString("Margem de lucro")))
                .andExpect(content().string(containsString("Preço de venda sugerido")))
                .andExpect(content().string(containsString("Lucro estimado")))
                .andExpect(content().string(containsString("1,38")))
                .andExpect(content().string(containsString("1,96")))
                .andExpect(content().string(not(containsString("Quantidade ajustada"))))
                .andExpect(content().string(not(containsString("Custo ajustado"))))
                .andExpect(content().string(not(containsString("Nova quantidade de porções"))));
    }

    @Test
    void formularioDeReceitaNaoTemAjusteDePorcoes() throws Exception {
        mvc.perform(get("/receitas/nova"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Porções produzidas")))
                .andExpect(content().string(not(containsString("Quantidade ajustada"))))
                .andExpect(content().string(not(containsString("Custo ajustado"))))
                .andExpect(content().string(not(containsString("Nova quantidade de porções"))));
    }

    @Test
    void receitaComUnidadeIncompativelVoltaAoFormularioComMensagem() throws Exception {
        mvc.perform(post("/receitas").with(csrf())
                        .param("nome", "Omelete")
                        .param("categoriaId", String.valueOf(categoriaId("Pratos principais")))
                        .param("porcoes", "1")
                        .param("margemLucro", "30")
                        .param("itens[0].ingredienteId", String.valueOf(ingredienteId("Ovos")))
                        .param("itens[0].quantidade", "100")
                        .param("itens[0].unidadeMedida", "G"))
                .andExpect(status().isOk())
                .andExpect(view().name("receitas/formulario"))
                .andExpect(content().string(containsString("não é compatível")));
    }

    @Test
    void receitaInvalidaMostraErrosDeValidacao() throws Exception {
        mvc.perform(post("/receitas").with(csrf())
                        .param("nome", "")
                        .param("porcoes", "0")
                        .param("margemLucro", "100"))
                .andExpect(status().isOk())
                .andExpect(view().name("receitas/formulario"))
                .andExpect(model().attributeHasFieldErrors("form", "nome", "categoriaId", "porcoes",
                        "margemLucro", "itens"))
                .andExpect(content().string(containsString("menor que 100%")));
    }

    @Test
    void excluiReceitaPelaPagina() throws Exception {
        Receita receita = criarReceita("Para excluir");

        mvc.perform(post("/receitas/{id}/excluir", receita.getId()).with(csrf()))
                .andExpect(redirectedUrl("/receitas"))
                .andExpect(flash().attributeExists("sucesso"));
        mvc.perform(get("/receitas/{id}", receita.getId()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void filtroDeReceitasPorNome() throws Exception {
        criarReceita("Torta de frango");

        mvc.perform(get("/receitas").param("nome", "torta"))
                .andExpect(content().string(containsString("Torta de frango")));
        mvc.perform(get("/receitas").param("nome", "inexistente"))
                .andExpect(content().string(containsString("Nenhuma receita encontrada")));
    }

    // ---------- ingredientes ----------

    @Test
    void cadastraIngredientePeloFormulario() throws Exception {
        mvc.perform(post("/ingredientes").with(csrf())
                        .param("nome", "Fubá")
                        .param("unidadeMedida", "KG")
                        .param("quantidadeCompra", "1")
                        .param("precoCompra", "6.40"))
                .andExpect(redirectedUrl("/ingredientes"))
                .andExpect(flash().attributeExists("sucesso"));

        Ingrediente fuba = ingredienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc("Fubá").get(0);
        assertThat(fuba.getPrecoCompra()).isEqualByComparingTo("6.40");
        assertThat(fuba.isPreCadastrado()).isFalse();
    }

    @Test
    void ingredienteInvalidoMostraErros() throws Exception {
        mvc.perform(post("/ingredientes").with(csrf())
                        .param("nome", "Ovos")
                        .param("unidadeMedida", "UN")
                        .param("quantidadeCompra", "0")
                        .param("precoCompra", "-1"))
                .andExpect(status().isOk())
                .andExpect(view().name("ingredientes/formulario"))
                .andExpect(model().attributeHasFieldErrors("form", "quantidadeCompra", "precoCompra"));
    }

    @Test
    void ingredienteUsadoNaoPodeSerExcluidoMasPodeSerDesativado() throws Exception {
        criarReceita("Usa farinha");
        Long farinha = ingredienteId("Farinha de trigo");

        mvc.perform(post("/ingredientes/{id}/excluir", farinha).with(csrf()))
                .andExpect(redirectedUrl("/ingredientes"))
                .andExpect(flash().attribute("erro", containsString("Desative")));

        mvc.perform(post("/ingredientes/{id}/desativar", farinha).with(csrf()))
                .andExpect(redirectedUrl("/ingredientes"));
        assertThat(ingredienteRepository.findById(farinha).orElseThrow().isAtivo()).isFalse();

        mvc.perform(get("/ingredientes").param("inativos", "true"))
                .andExpect(content().string(containsString("Desativado")));
    }

    // ---------- categorias ----------

    @Test
    void cadastraCategoriaPeloFormulario() throws Exception {
        mvc.perform(post("/categorias").with(csrf()).param("nome", "Lanches"))
                .andExpect(redirectedUrl("/categorias"))
                .andExpect(flash().attributeExists("sucesso"));
        assertThat(categoriaRepository.existsByNomeIgnoreCase("Lanches")).isTrue();
    }

    @Test
    void categoriaDuplicadaMostraErroNoCampo() throws Exception {
        mvc.perform(post("/categorias").with(csrf()).param("nome", "massas"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nome"))
                .andExpect(content().string(containsString("Já existe uma categoria")));
    }

    @Test
    void categoriaComReceitasNaoPodeSerExcluida() throws Exception {
        criarReceita("Receita da categoria");
        Long pratos = categoriaId("Pratos principais");

        mvc.perform(post("/categorias/{id}/excluir", pratos).with(csrf()))
                .andExpect(redirectedUrl("/categorias"))
                .andExpect(flash().attribute("erro", containsString("receita(s)")));
        assertThat(categoriaRepository.findById(pratos)).isPresent();
    }

    // ---------- relatórios ----------

    @Test
    void relatorioFiltraPeloPeriodoDeCriacao() throws Exception {
        criarReceita("Receita de hoje");
        String hoje = LocalDate.now().toString();

        RelatorioResponse doDia = relatorio(hoje, hoje);
        assertThat(doDia.receitas()).anyMatch(r -> r.nome().equals("Receita de hoje"));

        RelatorioResponse antigo = relatorio("2000-01-01", "2000-01-31");
        assertThat(antigo.totalReceitas()).isZero();
    }

    @Test
    void periodoInvalidoMostraMensagem() throws Exception {
        mvc.perform(get("/relatorios").param("inicio", "2026-12-31").param("fim", "2026-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("erroFiltro"))
                .andExpect(content().string(containsString("data inicial")));
    }

    @Test
    void apiDeRelatoriosRespondeJson() throws Exception {
        criarReceita("Receita da API");

        mvc.perform(get("/api/relatorios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").isNumber())
                .andExpect(jsonPath("$.criterio").value(containsString("data de criação")));
        mvc.perform(get("/api/relatorios/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIngredientes").isNumber());
        mvc.perform(get("/api/relatorios").param("inicio", "2026-12-31").param("fim", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    // ---------- auxiliares ----------

    private RelatorioResponse relatorio(String inicio, String fim) throws Exception {
        MvcResult resultado = mvc.perform(get("/relatorios").param("inicio", inicio).param("fim", fim))
                .andExpect(status().isOk())
                .andReturn();
        return (RelatorioResponse) resultado.getModelAndView().getModel().get("relatorio");
    }

    private Receita criarReceita(String nome) {
        return receitaService.criar(new ReceitaRequest(nome, null, "Modo de preparo.",
                categoriaId("Pratos principais"), 4, new BigDecimal("30"), null,
                List.of(new ItemReceitaRequest(ingredienteId("Farinha de trigo"), new BigDecimal("250"),
                        UnidadeMedida.G))));
    }

    private Long ingredienteId(String nome) {
        return ingredienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(nome).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow().getId();
    }

    private Long categoriaId(String nome) {
        return categoriaRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(nome).stream()
                .filter(c -> c.getNome().equals(nome)).map(Categoria::getId).findFirst().orElseThrow();
    }
}
