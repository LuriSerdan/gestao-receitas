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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Testes dos endpoints /api/ingredientes com persistência real (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class IngredienteApiIntegracaoTest {

    private static final String JSON_PANCETTA =
            "{\"nome\":\"Pancetta\",\"unidadeMedida\":\"KG\",\"precoCompra\":89.90,\"quantidadeCompra\":1}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ReceitaRepository receitaRepository;

    @Test
    void semLoginResponde401() throws Exception {
        mvc.perform(get("/api/ingredientes")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    void listaIngredientesIniciaisEFiltraPorNome() throws Exception {
        mvc.perform(get("/api/ingredientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Farinha de trigo")))
                .andExpect(jsonPath("$[*].nome", hasItem("Ovos")));

        mvc.perform(get("/api/ingredientes").param("nome", "FARINHA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value("Farinha de trigo"))
                .andExpect(jsonPath("$[0].unidadeMedida").value("KG"))
                .andExpect(jsonPath("$[0].preCadastrado").value(true));
    }

    @Test
    @WithMockUser
    void listaUnidadesDeMedida() throws Exception {
        mvc.perform(get("/api/ingredientes/unidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].codigo", hasItem("KG")));
    }

    @Test
    @WithMockUser
    void criaIngredienteEPersisteValoresExatos() throws Exception {
        mvc.perform(post("/api/ingredientes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_PANCETTA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Pancetta"))
                .andExpect(jsonPath("$.unidadeSigla").value("kg"))
                .andExpect(jsonPath("$.preCadastrado").value(false))
                .andExpect(jsonPath("$.ativo").value(true));

        Ingrediente salvo = ingredienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc("pancetta").get(0);
        assertThat(salvo.getPrecoCompra()).isEqualByComparingTo("89.90");
        assertThat(salvo.getQuantidadeCompra()).isEqualByComparingTo("1");
        assertThat(salvo.getUnidadeMedida()).isEqualTo(UnidadeMedida.KG);
    }

    @Test
    @WithMockUser
    void validaPrecoQuantidadeEUnidade() throws Exception {
        mvc.perform(post("/api/ingredientes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste\",\"unidadeMedida\":\"KG\",\"precoCompra\":-1,"
                                + "\"quantidadeCompra\":0,\"estoqueAtual\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.precoCompra").exists())
                .andExpect(jsonPath("$.campos.quantidadeCompra").exists())
                .andExpect(jsonPath("$.campos.estoqueAtual").exists());

        mvc.perform(post("/api/ingredientes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste\",\"unidadeMedida\":\"XICARA\",\"precoCompra\":5,"
                                + "\"quantidadeCompra\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.unidadeMedida", containsString("KG")));

        mvc.perform(post("/api/ingredientes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste\",\"precoCompra\":5.123,\"quantidadeCompra\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.unidadeMedida").exists())
                .andExpect(jsonPath("$.campos.precoCompra").exists());
    }

    @Test
    @WithMockUser
    void nomeDuplicadoResponde409() throws Exception {
        mvc.perform(post("/api/ingredientes").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"ovos\",\"unidadeMedida\":\"UN\",\"precoCompra\":15,\"quantidadeCompra\":12}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser
    void atualizaPrecoEUnidade() throws Exception {
        Ingrediente farinha = buscar("Farinha de trigo");

        mvc.perform(put("/api/ingredientes/{id}", farinha.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Farinha de trigo\",\"unidadeMedida\":\"G\",\"precoCompra\":4.20,"
                                + "\"quantidadeCompra\":500,\"estoqueAtual\":2000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadeMedida").value("G"))
                .andExpect(jsonPath("$.precoCompra").value(4.20));

        Ingrediente atualizado = ingredienteRepository.findById(farinha.getId()).orElseThrow();
        assertThat(atualizado.getPrecoCompra()).isEqualByComparingTo("4.20");
        assertThat(atualizado.getQuantidadeCompra()).isEqualByComparingTo("500");
        assertThat(atualizado.getEstoqueAtual()).isEqualByComparingTo("2000");
    }

    @Test
    @WithMockUser
    void desativaEReativa() throws Exception {
        Ingrediente sal = buscar("Sal refinado");

        mvc.perform(patch("/api/ingredientes/{id}/desativar", sal.getId()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(get("/api/ingredientes"))
                .andExpect(jsonPath("$[*].nome", not(hasItem("Sal refinado"))));
        mvc.perform(get("/api/ingredientes").param("incluirInativos", "true"))
                .andExpect(jsonPath("$[*].nome", hasItem("Sal refinado")));

        mvc.perform(patch("/api/ingredientes/{id}/reativar", sal.getId()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    @WithMockUser
    void excluiIngredienteSemUso() throws Exception {
        Ingrediente cebola = buscar("Cebola");

        mvc.perform(delete("/api/ingredientes/{id}", cebola.getId()).with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(ingredienteRepository.findById(cebola.getId())).isEmpty();
    }

    @Test
    @WithMockUser
    void naoExcluiNemMudaGrandezaDeIngredienteUsadoEmReceita() throws Exception {
        Ingrediente leite = buscar("Leite integral");
        Categoria bebidas = categoriaRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc("Bebidas").get(0);
        Receita vitamina = new Receita("Vitamina", bebidas, 2, new BigDecimal("40"));
        vitamina.adicionarItem(new ReceitaIngrediente(leite, new BigDecimal("300"), UnidadeMedida.ML));
        receitaRepository.save(vitamina);

        mvc.perform(delete("/api/ingredientes/{id}", leite.getId()).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem", containsString("Desative")));

        mvc.perform(put("/api/ingredientes/{id}", leite.getId()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Leite integral\",\"unidadeMedida\":\"KG\",\"precoCompra\":5.20,"
                                + "\"quantidadeCompra\":1}"))
                .andExpect(status().isConflict());

        assertThat(ingredienteRepository.findById(leite.getId())).isPresent();
    }

    @Test
    @WithMockUser
    void ingredienteInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/ingredientes/{id}", 999999)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/ingredientes/{id}", 999999).with(csrf())).andExpect(status().isNotFound());
    }

    private Ingrediente buscar(String nome) {
        return ingredienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(nome).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow();
    }
}
