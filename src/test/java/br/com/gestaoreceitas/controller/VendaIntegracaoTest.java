package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.VendaRepository;
import br.com.gestaoreceitas.service.Datas;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Vendas e faturamento real com persistência real (H2). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser
class VendaIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private VendaRepository vendaRepository;

    /**
     * Pão de 4 porções com 250 g de farinha (R$ 5,50/kg): custo R$ 1,375, R$ 0,3438 por porção;
     * preço sugerido com 30% = R$ 1,9643 -> R$ 0,49 por porção.
     */
    private Long criarPao() throws Exception {
        String json = "{\"nome\":\"Pão de venda\",\"categoriaId\":" + categoriaRepository.findAll().get(0).getId()
                + ",\"porcoes\":4,\"margemLucro\":30,\"ingredientes\":[{\"ingredienteId\":"
                + ingredienteRepository.findFirstByNomeIgnoreCase("Farinha de trigo").orElseThrow().getId()
                + ",\"quantidade\":250,\"unidadeMedida\":\"G\"}]}";
        String resposta = mvc.perform(post("/api/receitas").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private String venda(Long receitaId, LocalDate data, int porcoes, String preco) {
        return "{\"receitaId\":" + receitaId + ",\"dataVenda\":\"" + data + "\",\"quantidadePorcoes\":" + porcoes
                + (preco != null ? ",\"precoUnitario\":" + preco : "") + "}";
    }

    @Test
    void registraVendasEResumeOFaturamentoDoPeriodo() throws Exception {
        Long pao = criarPao();
        LocalDate hoje = Datas.hoje();

        mvc.perform(post("/api/vendas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(venda(pao, hoje, 10, "5.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valorTotal").value(50.00))
                .andExpect(jsonPath("$.custoTotal").value(3.44))
                .andExpect(jsonPath("$.lucro").value(46.56));

        // sem preço: usa o sugerido por porção (R$ 0,49)
        mvc.perform(post("/api/vendas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(venda(pao, hoje, 2, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precoUnitario").value(0.49))
                .andExpect(jsonPath("$.valorTotal").value(0.98));

        // venda antiga, fora do período filtrado
        mvc.perform(post("/api/vendas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(venda(pao, hoje.minusYears(1), 1, "5.00")))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/vendas/resumo").param("inicio", hoje.toString()).param("fim", hoje.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeVendas").value(2))
                .andExpect(jsonPath("$.porcoesVendidas").value(12))
                .andExpect(jsonPath("$.faturamento").value(50.98))
                .andExpect(jsonPath("$.porDia", hasSize(1)))
                .andExpect(jsonPath("$.porReceita[0].receitaNome").value("Pão de venda"));

        mvc.perform(get("/api/vendas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        // receita com vendas não pode ser excluída
        mvc.perform(delete("/api/receitas/{id}", pao).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem", containsString("venda")));
    }

    @Test
    void validacoesDaVenda() throws Exception {
        Long pao = criarPao();

        mvc.perform(post("/api/vendas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(venda(pao, Datas.hoje().plusDays(1), 1, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem", containsString("futuro")));

        mvc.perform(post("/api/vendas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(venda(pao, Datas.hoje(), 0, "-1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.quantidadePorcoes").exists())
                .andExpect(jsonPath("$.campos.precoUnitario").exists());

        mvc.perform(post("/api/vendas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(venda(999999L, Datas.hoje(), 1, null)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/vendas/resumo").param("inicio", "2026-02-01").param("fim", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void paginasDeVendas() throws Exception {
        Long pao = criarPao();

        mvc.perform(get("/vendas/nova").param("receitaId", String.valueOf(pao)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-preco=\"0.49\"")));

        mvc.perform(post("/vendas").with(csrf())
                        .param("receitaId", String.valueOf(pao))
                        .param("quantidadePorcoes", "3")
                        .param("precoUnitario", "4.50")
                        .param("dataVenda", Datas.hoje().toString())
                        .param("observacao", "Feira"))
                .andExpect(redirectedUrl("/vendas"))
                .andExpect(flash().attributeExists("sucesso"));

        mvc.perform(post("/vendas").with(csrf())
                        .param("receitaId", String.valueOf(pao))
                        .param("quantidadePorcoes", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("pelo menos 1 porção")));

        mvc.perform(get("/vendas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pão de venda")))
                .andExpect(content().string(containsString("13,50")))
                .andExpect(content().string(containsString("Feira")));

        mvc.perform(get("/vendas").param("todos", "true")).andExpect(status().isOk());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Faturamento do mês")));

        Long id = vendaRepository.findAll().get(0).getId();
        mvc.perform(post("/vendas/{id}/excluir", id).with(csrf()))
                .andExpect(redirectedUrl("/vendas"));
        assertThat(vendaRepository.findById(id)).isEmpty();
    }
}
