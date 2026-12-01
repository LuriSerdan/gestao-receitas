package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MovimentacaoEstoque;
import br.com.gestaoreceitas.model.TipoMovimentacao;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MovimentacaoEstoqueRepository;
import br.com.gestaoreceitas.repository.ProducaoRepository;
import br.com.gestaoreceitas.service.ProducaoService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Estoque e produção com persistência real (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser
class EstoqueProducaoIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private MovimentacaoEstoqueRepository movimentacaoRepository;

    @Autowired
    private ProducaoRepository producaoRepository;

    private Ingrediente ingrediente(String nome) {
        return ingredienteRepository.findFirstByNomeIgnoreCase(nome).orElseThrow();
    }

    private void entrada(String ingrediente, String quantidade, String unidade) throws Exception {
        mvc.perform(post("/api/estoque/{id}/entradas", ingrediente(ingrediente).getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\":" + quantidade + ",\"unidadeMedida\":\"" + unidade
                                + "\",\"observacao\":\"Compra\"}"))
                .andExpect(status().isCreated());
    }

    /** Bolo de 4 porções: 250 g de farinha (R$ 5,50/kg) + 2 ovos (R$ 13,90/dúzia). */
    private Long criarBolo() throws Exception {
        String json = "{\"nome\":\"Bolo de estoque\",\"categoriaId\":" + categoriaRepository.findAll().get(0).getId()
                + ",\"porcoes\":4,\"margemLucro\":30,\"ingredientes\":["
                + "{\"ingredienteId\":" + ingrediente("Farinha de trigo").getId()
                + ",\"quantidade\":250,\"unidadeMedida\":\"G\"},"
                + "{\"ingredienteId\":" + ingrediente("Ovos").getId() + ",\"quantidade\":2,\"unidadeMedida\":\"UN\"}]}";
        String resposta = mvc.perform(post("/api/receitas").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    @Test
    void entradaEmOutraUnidadeEConvertida() throws Exception {
        entrada("Farinha de trigo", "1", "KG");
        entrada("Farinha de trigo", "500", "G");

        assertThat(ingrediente("Farinha de trigo").getEstoqueAtual()).isEqualByComparingTo("1.5");
        mvc.perform(get("/api/estoque/movimentacoes").param("ingredienteId",
                        String.valueOf(ingrediente("Farinha de trigo").getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("ENTRADA"))
                .andExpect(jsonPath("$[0].quantidade").value(0.5))
                .andExpect(jsonPath("$[0].estoqueResultante").value(1.5));

        mvc.perform(post("/api/estoque/{id}/entradas", ingrediente("Ovos").getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\":1,\"unidadeMedida\":\"KG\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void producaoBaixaOEstoqueEBloqueiaFaltaDeEstoque() throws Exception {
        entrada("Farinha de trigo", "1", "KG");
        entrada("Ovos", "12", "UN");
        Long bolo = criarBolo();

        mvc.perform(get("/api/producoes/necessidades").param("receitaId", String.valueOf(bolo)).param("lotes", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].necessario").value(0.5))
                .andExpect(jsonPath("$[0].suficiente").value(true));

        mvc.perform(post("/api/producoes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receitaId\":" + bolo + ",\"lotes\":2,\"observacao\":\"Encomenda\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lotes").value(2))
                .andExpect(jsonPath("$.porcoes").value(8));

        assertThat(ingrediente("Farinha de trigo").getEstoqueAtual()).isEqualByComparingTo("0.5");
        assertThat(ingrediente("Ovos").getEstoqueAtual()).isEqualByComparingTo("8");
        List<MovimentacaoEstoque> saidas = movimentacaoRepository.recentes(PageRequest.of(0, 10)).stream()
                .filter(m -> m.getTipo() == TipoMovimentacao.SAIDA_PRODUCAO).toList();
        assertThat(saidas).hasSize(2);

        // 3 lotes precisam de 0,75 kg de farinha, mas só há 0,5 kg
        mvc.perform(post("/api/producoes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receitaId\":" + bolo + ",\"lotes\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem", containsString("Estoque insuficiente")))
                .andExpect(jsonPath("$.mensagem", containsString("Farinha de trigo")));
        assertThat(producaoRepository.countByReceitaId(bolo)).isEqualTo(1);
        assertThat(ingrediente("Farinha de trigo").getEstoqueAtual()).isEqualByComparingTo("0.5");

        mvc.perform(get("/api/producoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].receitaNome", hasItem("Bolo de estoque")));

        // receita com produção não pode ser excluída
        mvc.perform(delete("/api/receitas/{id}", bolo).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void dataFuturaERejeitada() throws Exception {
        Long bolo = criarBolo();

        mvc.perform(post("/api/producoes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receitaId\":" + bolo + ",\"lotes\":1,\"dataProducao\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem", containsString("futuro")));
    }

    @Test
    void ajusteNoCadastroEAlertaDeEstoqueBaixo() throws Exception {
        Ingrediente ovos = ingrediente("Ovos");

        mvc.perform(put("/api/ingredientes/{id}", ovos.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ovos\",\"unidadeMedida\":\"UN\",\"precoCompra\":13.90,"
                                + "\"quantidadeCompra\":12,\"estoqueAtual\":6,\"estoqueMinimo\":12}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacaoEstoque").value("BAIXO"));

        assertThat(movimentacaoRepository.doIngrediente(ovos.getId(), PageRequest.of(0, 5)))
                .extracting(MovimentacaoEstoque::getTipo).containsExactly(TipoMovimentacao.AJUSTE);

        mvc.perform(get("/api/estoque/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Ovos")));

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Estoque baixo")));
    }

    @Test
    void paginasDeEstoqueEProducao() throws Exception {
        entrada("Farinha de trigo", "1", "KG");
        entrada("Ovos", "12", "UN");
        Long bolo = criarBolo();
        Long farinha = ingrediente("Farinha de trigo").getId();

        mvc.perform(post("/ingredientes/{id}/entradas", farinha).with(csrf())
                        .param("quantidade", "250")
                        .param("unidadeMedida", "G")
                        .param("observacao", "Compra extra"))
                .andExpect(redirectedUrl("/ingredientes/" + farinha + "#estoque"))
                .andExpect(flash().attributeExists("sucesso"));
        assertThat(ingrediente("Farinha de trigo").getEstoqueAtual()).isEqualByComparingTo("1.25");

        mvc.perform(get("/ingredientes/{id}", farinha))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Compra extra")));

        mvc.perform(get("/estoque"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Últimas movimentações")))
                .andExpect(content().string(containsString("Farinha de trigo")));

        mvc.perform(get("/producoes/nova").param("receitaId", String.valueOf(bolo)).param("lotes", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Estoque suficiente")));

        mvc.perform(post("/producoes").with(csrf())
                        .param("receitaId", String.valueOf(bolo))
                        .param("lotes", "1")
                        .param("dataProducao", ProducaoService.hoje().toString()))
                .andExpect(redirectedUrl("/producoes"))
                .andExpect(flash().attributeExists("sucesso"));

        mvc.perform(post("/producoes").with(csrf())
                        .param("receitaId", String.valueOf(bolo))
                        .param("lotes", "100"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Estoque insuficiente")));

        mvc.perform(get("/producoes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bolo de estoque")));

        mvc.perform(post("/receitas/{id}/excluir", bolo).with(csrf()))
                .andExpect(redirectedUrl("/receitas/" + bolo))
                .andExpect(flash().attributeExists("erro"));
    }
}
