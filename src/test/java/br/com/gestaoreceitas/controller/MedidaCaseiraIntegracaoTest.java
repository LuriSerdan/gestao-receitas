package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.ReceitaForm;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MedidaCaseiraRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Medidas caseiras (conversões cadastradas) com persistência real (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser
class MedidaCaseiraIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private MedidaCaseiraRepository medidaCaseiraRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ReceitaRepository receitaRepository;

    private Ingrediente ingrediente(String nome) {
        return ingredienteRepository.findFirstByNomeIgnoreCase(nome).orElseThrow();
    }

    private MedidaCaseira medida(String ingrediente, String nome) {
        return medidaCaseiraRepository.findByIngredienteIdOrderByNomeAsc(ingrediente(ingrediente).getId()).stream()
                .filter(m -> m.getNome().equals(nome)).findFirst().orElseThrow();
    }

    private Long categoriaId() {
        return categoriaRepository.findAll().get(0).getId();
    }

    /** Receita com 2 xícaras de farinha (1 xícara = 120 g): 240 g x R$ 5,50/kg = R$ 1,32. */
    private String jsonReceitaComXicaras(String nome) {
        return "{\"nome\":\"" + nome + "\",\"categoriaId\":" + categoriaId() + ",\"porcoes\":4,\"margemLucro\":30,"
                + "\"ingredientes\":[{\"ingredienteId\":" + ingrediente("Farinha de trigo").getId()
                + ",\"quantidade\":2,\"medidaId\":" + medida("Farinha de trigo", "xícara (chá)").getId() + "}]}";
    }

    @Test
    void cargaInicialCadastraMedidasDeReferencia() throws Exception {
        assertThat(medida("Farinha de trigo", "xícara (chá)").getQuantidade()).isEqualByComparingTo("120");
        assertThat(medida("Cebola", "unidade média").getQuantidade()).isEqualByComparingTo("150");

        mvc.perform(get("/api/ingredientes/{id}/medidas", ingrediente("Leite integral").getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("copo americano")))
                .andExpect(jsonPath("$[*].rotulo", hasItem("xícara (chá) (240 ml)")));
    }

    @Test
    void criaEExcluiMedidaPelaApi() throws Exception {
        Long ovos = ingrediente("Ovos").getId();

        mvc.perform(post("/api/ingredientes/{id}/medidas", ovos).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"dúzia\",\"quantidade\":12,\"unidadeMedida\":\"UN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("dúzia"))
                .andExpect(jsonPath("$.unidadeSigla").value("un"));

        mvc.perform(post("/api/ingredientes/{id}/medidas", ovos).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Dúzia\",\"quantidade\":12,\"unidadeMedida\":\"UN\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/ingredientes/{id}/medidas", ovos).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"xícara\",\"quantidade\":200,\"unidadeMedida\":\"G\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/ingredientes/{id}/medidas", ovos).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"quantidade\":0,\"unidadeMedida\":\"UN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.quantidade").exists());

        Long duzia = medida("Ovos", "dúzia").getId();
        mvc.perform(delete("/api/ingredientes/{id}/medidas/{m}", ovos, duzia).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(medidaCaseiraRepository.findById(duzia)).isEmpty();
    }

    @Test
    void receitaPelaApiCalculaComAEquivalencia() throws Exception {
        mvc.perform(post("/api/receitas").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonReceitaComXicaras("Bolo de xícara")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.custoTotal").value(1.32))
                .andExpect(jsonPath("$.ingredientes[0].quantidade").value(2))
                .andExpect(jsonPath("$.ingredientes[0].medidaNome").value("xícara (chá)"))
                .andExpect(jsonPath("$.ingredientes[0].unidadeMedida").value("G"))
                .andExpect(jsonPath("$.ingredientes[0].quantidadeEquivalente").value(240.0));

        // a simulação usa a mesma regra
        mvc.perform(post("/api/receitas/simular").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonReceitaComXicaras("Simulação")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.custoTotal").value(1.32));
    }

    @Test
    void itemSemUnidadeESemMedidaERejeitado() throws Exception {
        String json = "{\"nome\":\"Sem unidade\",\"categoriaId\":" + categoriaId() + ",\"porcoes\":1,\"margemLucro\":30,"
                + "\"ingredientes\":[{\"ingredienteId\":" + ingrediente("Farinha de trigo").getId()
                + ",\"quantidade\":2}]}";

        mvc.perform(post("/api/receitas").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos['ingredientes[0].unidadeInformada']").exists());
    }

    @Test
    void medidaUsadaEmReceitaNaoPodeSerExcluida() throws Exception {
        mvc.perform(post("/api/receitas").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonReceitaComXicaras("Bolo protegido")))
                .andExpect(status().isCreated());
        MedidaCaseira xicara = medida("Farinha de trigo", "xícara (chá)");

        mvc.perform(delete("/api/ingredientes/{id}/medidas/{m}", ingrediente("Farinha de trigo").getId(),
                        xicara.getId()).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem", containsString("usada em 1 receita")));
        assertThat(medidaCaseiraRepository.findById(xicara.getId())).isPresent();
    }

    @Test
    void naoMudaGrandezaDeIngredienteComMedidas() throws Exception {
        Ingrediente alho = ingrediente("Alho");

        mvc.perform(put("/api/ingredientes/{id}", alho.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Alho\",\"unidadeMedida\":\"UN\",\"precoCompra\":1.50,"
                                + "\"quantidadeCompra\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem", containsString("medida")));
    }

    @Test
    void excluirIngredienteSemUsoApagaAsMedidas() throws Exception {
        Ingrediente cebola = ingrediente("Cebola");

        mvc.perform(delete("/api/ingredientes/{id}", cebola.getId()).with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(medidaCaseiraRepository.countByIngredienteId(cebola.getId())).isZero();
    }

    @Test
    void cadastraMedidaEReceitaPelasPaginas() throws Exception {
        Long manteiga = ingrediente("Manteiga").getId();

        mvc.perform(post("/ingredientes/{id}/medidas", manteiga).with(csrf())
                        .param("nome", "tablete")
                        .param("quantidade", "200")
                        .param("unidadeMedida", "G"))
                .andExpect(redirectedUrl("/ingredientes/" + manteiga + "#medidas"))
                .andExpect(flash().attributeExists("sucesso"));

        mvc.perform(post("/ingredientes/{id}/medidas", manteiga).with(csrf())
                        .param("nome", "copo")
                        .param("quantidade", "200")
                        .param("unidadeMedida", "ML"))
                .andExpect(flash().attributeExists("erro"));

        mvc.perform(get("/ingredientes/{id}", manteiga))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Medidas caseiras")))
                .andExpect(content().string(containsString("tablete")));

        MedidaCaseira colher = medida("Manteiga", "colher (sopa)");
        MvcResult resultado = mvc.perform(post("/receitas").with(csrf())
                        .param("nome", "Farofa")
                        .param("categoriaId", String.valueOf(categoriaId()))
                        .param("porcoes", "2")
                        .param("margemLucro", "30")
                        .param("itens[0].ingredienteId", String.valueOf(manteiga))
                        .param("itens[0].quantidade", "3")
                        .param("itens[0].unidadeMedida", "M" + colher.getId()))
                .andExpect(redirectedUrlPattern("/receitas/*"))
                .andReturn();

        // 3 colheres x 20 g = 60 g de manteiga (R$ 11,90 por 200 g) = R$ 3,57
        Long receitaId = Long.valueOf(resultado.getResponse().getRedirectedUrl().replace("/receitas/", ""));
        Receita receita = receitaRepository.findComItensById(receitaId).orElseThrow();
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("3.57");
        assertThat(receita.getItens().get(0).getMedida().getId()).isEqualTo(colher.getId());

        mvc.perform(get("/receitas/{id}", receitaId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("colher (sopa)")))
                .andExpect(content().string(containsString("= 60 g")));

        MvcResult edicao = mvc.perform(get("/receitas/{id}/editar", receitaId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"M" + colher.getId() + "\"")))
                .andReturn();
        ReceitaForm form = (ReceitaForm) edicao.getModelAndView().getModel().get("form");
        assertThat(form.getItens().get(0).getUnidadeMedida()).isEqualTo("M" + colher.getId());
    }
}
