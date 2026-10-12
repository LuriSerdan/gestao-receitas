package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Testes dos endpoints /api/categorias com persistência real (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CategoriaApiIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private ReceitaRepository receitaRepository;

    @Test
    void semLoginResponde401() throws Exception {
        mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void listaCategoriasIniciaisEFiltraPorNome() throws Exception {
        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Massas")))
                .andExpect(jsonPath("$[*].nome", hasItem("Sobremesas")));

        mvc.perform(get("/api/categorias").param("nome", "sobre"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Sobremesas")))
                .andExpect(jsonPath("$[*].nome", not(hasItem("Massas"))));
    }

    @Test
    @WithMockUser
    void criaCategoriaEPersiste() throws Exception {
        mvc.perform(post("/api/categorias").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Lanches\",\"descricao\":\"Sanduíches e salgados\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Lanches"));

        assertThat(categoriaRepository.existsByNomeIgnoreCase("lanches")).isTrue();
    }

    @Test
    @WithMockUser
    void nomeDuplicadoResponde409() throws Exception {
        mvc.perform(post("/api/categorias").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"MASSAS\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos.nome").exists());
    }

    @Test
    @WithMockUser
    void nomeVazioResponde400() throws Exception {
        mvc.perform(post("/api/categorias").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());
    }

    @Test
    @WithMockUser
    void semCsrfResponde403() throws Exception {
        mvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Lanches\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void atualizaCategoria() throws Exception {
        Categoria categoria = categoriaRepository.save(new Categoria("Petiscos", null));

        mvc.perform(put("/api/categorias/{id}", categoria.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Petiscos de bar\",\"descricao\":\"Porções\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Petiscos de bar"));

        assertThat(categoriaRepository.findById(categoria.getId()).orElseThrow().getNome())
                .isEqualTo("Petiscos de bar");
    }

    @Test
    @WithMockUser
    void excluiCategoriaSemReceitas() throws Exception {
        Categoria categoria = categoriaRepository.save(new Categoria("Temporária", null));

        mvc.perform(delete("/api/categorias/{id}", categoria.getId()).with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(categoriaRepository.findById(categoria.getId())).isEmpty();
    }

    @Test
    @WithMockUser
    void naoExcluiCategoriaComReceitas() throws Exception {
        Categoria categoria = categoriaRepository.save(new Categoria("Com receitas", null));
        Ingrediente ovos = ingredienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc("Ovos").get(0);
        Receita omelete = new Receita("Omelete", categoria, 1, new BigDecimal("30"));
        omelete.adicionarItem(new ReceitaIngrediente(ovos, new BigDecimal("3"), UnidadeMedida.UN));
        receitaRepository.save(omelete);

        mvc.perform(delete("/api/categorias/{id}", categoria.getId()).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("1 receita(s)")));

        assertThat(categoriaRepository.findById(categoria.getId())).isPresent();
    }

    @Test
    @WithMockUser
    void categoriaInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/categorias/{id}", 999999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/categorias/abc")).andExpect(status().isBadRequest());
    }
}
