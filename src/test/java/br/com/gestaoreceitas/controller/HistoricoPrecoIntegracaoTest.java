package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.repository.HistoricoPrecoRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Histórico de preços dos ingredientes, com persistência real (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HistoricoPrecoIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private HistoricoPrecoRepository historicoPrecoRepository;

    private Ingrediente buscar(String nome) {
        return ingredienteRepository.findAll().stream()
                .filter(i -> i.getNome().equals(nome))
                .findFirst().orElseThrow();
    }

    @Test
    void cargaInicialGeraUmRegistroParaCadaIngrediente() {
        assertThat(historicoPrecoRepository.findIngredientesSemHistorico()).isEmpty();
        assertThat(historicoPrecoRepository.countByIngredienteId(buscar("Farinha de trigo").getId())).isEqualTo(1);
    }

    @Test
    @WithMockUser
    void criarAlterarPrecoEAlterarSoONome() throws Exception {
        mvc.perform(post("/api/ingredientes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Queijo minas\",\"unidadeMedida\":\"KG\",\"precoCompra\":40.00,"
                                + "\"quantidadeCompra\":1}"))
                .andExpect(status().isCreated());
        Long id = buscar("Queijo minas").getId();
        assertThat(historicoPrecoRepository.countByIngredienteId(id)).isEqualTo(1);

        // 500 g por R$ 24,00 = R$ 48,00/kg -> alta de 20%
        mvc.perform(put("/api/ingredientes/{id}", id).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Queijo minas\",\"unidadeMedida\":\"G\",\"precoCompra\":24.00,"
                                + "\"quantidadeCompra\":500}"))
                .andExpect(status().isOk());

        // só o nome muda: não gera registro
        mvc.perform(put("/api/ingredientes/{id}", id).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Queijo minas frescal\",\"unidadeMedida\":\"G\",\"precoCompra\":24.00,"
                                + "\"quantidadeCompra\":500}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/ingredientes/{id}/historico", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].precoReferencia").value(40.00))
                .andExpect(jsonPath("$[0].unidadeReferencia").value("kg"))
                .andExpect(jsonPath("$[0].variacaoPercentual").value(nullValue()))
                .andExpect(jsonPath("$[1].unidadeSigla").value("g"))
                .andExpect(jsonPath("$[1].precoReferencia").value(48.00))
                .andExpect(jsonPath("$[1].variacaoPercentual").value(20.00));
    }

    @Test
    @WithMockUser
    void historicoDeIngredienteInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/ingredientes/{id}/historico", 999999)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void excluirIngredienteSemUsoApagaOHistorico() throws Exception {
        Ingrediente cebola = buscar("Cebola");
        assertThat(historicoPrecoRepository.countByIngredienteId(cebola.getId())).isEqualTo(1);

        mvc.perform(delete("/api/ingredientes/{id}", cebola.getId()).with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(ingredienteRepository.findById(cebola.getId())).isEmpty();
        assertThat(historicoPrecoRepository.countByIngredienteId(cebola.getId())).isZero();
    }

    @Test
    @WithMockUser
    void paginaDeDetalheMostraOHistorico() throws Exception {
        Ingrediente farinha = buscar("Farinha de trigo");

        mvc.perform(get("/ingredientes/{id}", farinha.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Histórico de preços")))
                .andExpect(content().string(containsString("Farinha de trigo")))
                .andExpect(content().string(containsString("/kg")));
    }

    @Test
    @WithMockUser
    void paginaDeIngredienteInexistenteResponde404() throws Exception {
        mvc.perform(get("/ingredientes/{id}", 999999)).andExpect(status().isNotFound());
    }
}
