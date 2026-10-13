package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes dos endpoints /api/receitas com persistência real (H2) e os
 * ingredientes da carga inicial (preços de referência).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser
class ReceitaApiIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ReceitaRepository receitaRepository;

    // ---------- cadastro e cálculo ----------

    @Test
    void criaBoloComCalculosCorretos() throws Exception {
        criarBolo(40)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.nome").value("Bolo simples"))
                .andExpect(jsonPath("$.categoriaNome").value("Bolos e doces"))
                .andExpect(jsonPath("$.porcoes").value(12))
                .andExpect(jsonPath("$.dataCriacao").exists())
                .andExpect(jsonPath("$.ingredientes", hasSize(6)))
                // 2,75 + 1,44 + 3,475 + 1,248 + 5,95 + 0,45 = 15,313
                .andExpect(jsonPath("$.custoTotal").value(15.31))
                .andExpect(jsonPath("$.custoPorPorcao").value(1.28))
                .andExpect(jsonPath("$.margemLucro").value(40.00))
                .andExpect(jsonPath("$.precoVendaSugerido").value(25.52))
                .andExpect(jsonPath("$.lucroEstimado").value(10.21));
    }

    @Test
    void persisteValoresComQuatroCasas() throws Exception {
        long id = idDe(criarBolo(40));

        Receita salva = receitaRepository.findComItensById(id).orElseThrow();
        assertThat(salva.getCustoTotal()).isEqualByComparingTo("15.3130");
        assertThat(salva.getPrecoVendaSugerido()).isEqualByComparingTo("25.5217");
        assertThat(salva.getItens()).hasSize(6);
    }

    @Test
    void exemploDoEnunciadoCustoCemMargemTrinta() throws Exception {
        Ingrediente insumo = ingredienteRepository.save(
                new Ingrediente("Insumo de teste", UnidadeMedida.UN, new BigDecimal("100.00"), BigDecimal.ONE, false));

        Map<String, Object> corpo = receita("Prato teste", categoriaId("Pratos principais"), 1, 30,
                List.of(item(insumo.getId(), 1, "UN")));

        enviar(post("/api/receitas"), corpo)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.custoTotal").value(100.00))
                .andExpect(jsonPath("$.precoVendaSugerido").value(142.86))
                .andExpect(jsonPath("$.lucroEstimado").value(42.86));
    }

    // ---------- consulta ----------

    @Test
    void buscaPorIdComIngredientesECustos() throws Exception {
        long id = idDe(criarBolo(40));

        mvc.perform(get("/api/receitas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modoPreparo").value("Misture tudo e asse por 40 minutos."))
                .andExpect(jsonPath("$.ingredientes[?(@.ingredienteNome == 'Farinha de trigo')].custo").value(hasItem(2.75)))
                .andExpect(jsonPath("$.ingredientes[?(@.ingredienteNome == 'Ovos')].unidadeMedida").value(hasItem("UN")));
    }

    @Test
    void listaComFiltroPorNomeECategoria() throws Exception {
        criarBolo(40);
        enviar(post("/api/receitas"), receita("Suco de laranja", categoriaId("Bebidas"), 2, 50,
                List.of(item(ingredienteId("Açúcar refinado"), 20, "G"))))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/receitas").param("nome", "BOLO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Bolo simples")))
                .andExpect(jsonPath("$[*].nome", not(hasItem("Suco de laranja"))));

        mvc.perform(get("/api/receitas").param("categoriaId", String.valueOf(categoriaId("Bebidas"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Suco de laranja")))
                .andExpect(jsonPath("$[*].nome", not(hasItem("Bolo simples"))))
                .andExpect(jsonPath("$[0].precoVendaSugerido").exists())
                .andExpect(jsonPath("$[0].ingredientes").doesNotExist());
    }

    // ---------- edição e recálculo ----------

    @Test
    void alterarAMargemRecalculaOPreco() throws Exception {
        long id = idDe(criarBolo(40));

        enviar(put("/api/receitas/{id}", id), corpoDoBolo(50))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.custoTotal").value(15.31))
                .andExpect(jsonPath("$.precoVendaSugerido").value(30.63))   // 15,313 / 0,50
                .andExpect(jsonPath("$.lucroEstimado").value(15.31));
    }

    @Test
    void editarIngredientesDaReceita() throws Exception {
        long id = idDe(criarBolo(40));
        Map<String, Object> corpo = receita("Bolo simples", categoriaId("Bolos e doces"), 12, 40, List.of(
                item(ingredienteId("Farinha de trigo"), 1, "KG"),    // 5,50
                item(ingredienteId("Ovos"), 6, "UN")));              // 6,95

        enviar(put("/api/receitas/{id}", id), corpo)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredientes", hasSize(2)))
                .andExpect(jsonPath("$.custoTotal").value(12.45));
    }

    @Test
    void alterarOPrecoDoIngredienteRecalculaAsReceitas() throws Exception {
        long id = idDe(criarBolo(40));
        Ingrediente farinha = ingredienteRepository.findById(ingredienteId("Farinha de trigo")).orElseThrow();

        // farinha de R$ 5,50 para R$ 11,00 o kg: 500 g passam de 2,75 para 5,50 -> total 18,063
        Map<String, Object> novoPreco = new LinkedHashMap<>();
        novoPreco.put("nome", farinha.getNome());
        novoPreco.put("unidadeMedida", "KG");
        novoPreco.put("precoCompra", 11.00);
        novoPreco.put("quantidadeCompra", 1);
        enviar(put("/api/ingredientes/{id}", farinha.getId()), novoPreco).andExpect(status().isOk());

        mvc.perform(get("/api/receitas/{id}", id))
                .andExpect(jsonPath("$.custoTotal").value(18.06))
                .andExpect(jsonPath("$.precoVendaSugerido").value(30.11));   // 18,063 / 0,60 = 30,105
    }

    // ---------- validações ----------

    @Test
    void margemMaiorOuIgualACemOuNegativaERejeitada() throws Exception {
        enviar(post("/api/receitas"), corpoDoBolo(100))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.margemLucro").exists());
        enviar(post("/api/receitas"), corpoDoBolo(150))
                .andExpect(status().isBadRequest());
        enviar(post("/api/receitas"), corpoDoBolo(-5))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.margemLucro").exists());
    }

    @Test
    void receitaSemIngredientesOuSemCategoriaERejeitada() throws Exception {
        Map<String, Object> semIngredientes = receita("Vazia", categoriaId("Massas"), 2, 30, List.of());
        enviar(post("/api/receitas"), semIngredientes)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.ingredientes").exists());

        Map<String, Object> categoriaInvalida = receita("Sem categoria", 999999L, 2, 30,
                List.of(item(ingredienteId("Ovos"), 2, "UN")));
        enviar(post("/api/receitas"), categoriaInvalida)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem", containsString("categoria")));
    }

    @Test
    void unidadeIncompativelERejeitada() throws Exception {
        Map<String, Object> corpo = receita("Omelete", categoriaId("Pratos principais"), 1, 30,
                List.of(item(ingredienteId("Ovos"), 100, "G")));

        enviar(post("/api/receitas"), corpo)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem", containsString("não é compatível")));
    }

    @Test
    void quantidadeEPorcoesInvalidasSaoRejeitadas() throws Exception {
        Map<String, Object> corpo = receita("Omelete", categoriaId("Pratos principais"), 0, 30,
                List.of(item(ingredienteId("Ovos"), 0, "UN")));

        enviar(post("/api/receitas"), corpo)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.porcoes").exists())
                .andExpect(jsonPath("$.campos['ingredientes[0].quantidade']").exists());
    }

    // ---------- exclusão, simulação e segurança ----------

    @Test
    void excluiReceita() throws Exception {
        long id = idDe(criarBolo(40));

        mvc.perform(delete("/api/receitas/{id}", id).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/receitas/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void ingredienteUsadoNaReceitaNaoPodeSerExcluido() throws Exception {
        criarBolo(40);

        mvc.perform(delete("/api/ingredientes/{id}", ingredienteId("Fermento químico em pó")).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void simulaSemSalvar() throws Exception {
        long antes = receitaRepository.count();
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("porcoes", 4);
        corpo.put("margemLucro", 30);
        corpo.put("ingredientes", List.of(item(ingredienteId("Farinha de trigo"), 1000, "G")));   // 5,50

        enviar(post("/api/receitas/simular"), corpo)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.custoTotal").value(5.50))
                .andExpect(jsonPath("$.custoPorPorcao").value(1.38))      // 1,375
                .andExpect(jsonPath("$.precoVendaSugerido").value(7.86))  // 7,857
                .andExpect(jsonPath("$.ingredientes[0].custo").value(5.50));

        assertThat(receitaRepository.count()).isEqualTo(antes);
    }

    @Test
    @WithMockUser
    void semCsrfResponde403() throws Exception {
        mvc.perform(post("/api/receitas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(corpoDoBolo(40))))
                .andExpect(status().isForbidden());
    }

    // ---------- auxiliares ----------

    private ResultActions criarBolo(int margem) throws Exception {
        return enviar(post("/api/receitas"), corpoDoBolo(margem));
    }

    /** Bolo de 12 porções com ingredientes da carga inicial, em unidades diferentes das de compra. */
    private Map<String, Object> corpoDoBolo(int margem) {
        Map<String, Object> corpo = receita("Bolo simples", categoriaId("Bolos e doces"), 12, margem, List.of(
                item(ingredienteId("Farinha de trigo"), 500, "G"),       // 5,50/kg   -> 2,75
                item(ingredienteId("Açúcar refinado"), 300, "G"),        // 4,80/kg   -> 1,44
                item(ingredienteId("Ovos"), 3, "UN"),                    // 13,90/12  -> 3,475
                item(ingredienteId("Leite integral"), 240, "ML"),        // 5,20/L    -> 1,248
                item(ingredienteId("Manteiga"), 100, "G"),               // 11,90/200g-> 5,95
                item(ingredienteId("Fermento químico em pó"), 10, "G")   // 4,50/100g -> 0,45
        ));
        corpo.put("modoPreparo", "Misture tudo e asse por 40 minutos.");
        return corpo;
    }

    private static Map<String, Object> receita(String nome, Long categoriaId, int porcoes, int margem,
                                               List<Map<String, Object>> itens) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nome", nome);
        corpo.put("descricao", "Receita de teste");
        corpo.put("categoriaId", categoriaId);
        corpo.put("porcoes", porcoes);
        corpo.put("margemLucro", margem);
        corpo.put("ingredientes", itens);
        return corpo;
    }

    private static Map<String, Object> item(Long ingredienteId, Number quantidade, String unidade) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("ingredienteId", ingredienteId);
        item.put("quantidade", quantidade);
        item.put("unidadeMedida", unidade);
        return item;
    }

    private ResultActions enviar(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requisicao,
                                 Object corpo) throws Exception {
        return mvc.perform(requisicao.with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(corpo)));
    }

    private long idDe(ResultActions resultado) throws Exception {
        String json = resultado.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode no = objectMapper.readTree(json);
        return no.get("id").asLong();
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
