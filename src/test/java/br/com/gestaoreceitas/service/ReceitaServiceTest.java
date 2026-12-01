package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.ItemReceitaRequest;
import br.com.gestaoreceitas.dto.ReceitaRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MedidaCaseiraRepository;
import br.com.gestaoreceitas.repository.ProducaoRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import br.com.gestaoreceitas.repository.VendaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static br.com.gestaoreceitas.model.UnidadeMedida.G;
import static br.com.gestaoreceitas.model.UnidadeMedida.KG;
import static br.com.gestaoreceitas.model.UnidadeMedida.L;
import static br.com.gestaoreceitas.model.UnidadeMedida.UN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) do cadastro, edição e recálculo de receitas. */
@ExtendWith(MockitoExtension.class)
class ReceitaServiceTest {

    @Mock
    private ReceitaRepository receitaRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private IngredienteRepository ingredienteRepository;

    @Mock
    private MedidaCaseiraRepository medidaCaseiraRepository;

    @Mock
    private ProducaoRepository producaoRepository;

    @Mock
    private VendaRepository vendaRepository;

    private ReceitaService receitaService;

    private Categoria bolos;
    private Ingrediente farinha;   // R$ 8,00 por 1 kg
    private Ingrediente ovos;      // R$ 12,00 por 12 un
    private Ingrediente leite;     // R$ 5,00 por 1 L

    @BeforeEach
    void preparar() {
        receitaService = new ReceitaService(receitaRepository, categoriaRepository, ingredienteRepository,
                new CalculoCustoService(), medidaCaseiraRepository, producaoRepository,
                vendaRepository);
        bolos = comId(new Categoria("Bolos e doces", null), 1L);
        farinha = comId(new Ingrediente("Farinha", KG, bd("8.00"), bd("1"), true), 10L);
        ovos = comId(new Ingrediente("Ovos", UN, bd("12.00"), bd("12"), true), 20L);
        leite = comId(new Ingrediente("Leite", L, bd("5.00"), bd("1"), true), 30L);
    }

    @Test
    void criarCalculaCustosPrecoELucro() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha, ovos));
        when(receitaRepository.save(any(Receita.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Receita receita = receitaService.criar(requisicao(4, "30",
                item(10L, "250", G),     // 8,00 x 0,25 = 2,00
                item(20L, "2", UN)));    // 12,00 x 2 / 12 = 2,00

        assertThat(receita.getItens()).hasSize(2);
        assertThat(receita.getItens().get(0).getCusto()).isEqualByComparingTo("2.00");
        assertThat(receita.getItens().get(1).getCusto()).isEqualByComparingTo("2.00");
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("4.00");
        assertThat(receita.getCustoPorPorcao()).isEqualByComparingTo("1.00");
        assertThat(receita.getPrecoVendaSugerido()).isEqualByComparingTo("5.7143");   // 4 / 0,70
        assertThat(receita.getLucroEstimado()).isEqualByComparingTo("1.7143");
        assertThat(receita.getCategoria()).isSameAs(bolos);
    }

    @Test
    void margemInvalidaERejeitadaAntesDeConsultarOBanco() {
        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "100", item(10L, "250", G))))
                .isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "-1", item(10L, "250", G))))
                .isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(categoriaRepository, ingredienteRepository, receitaRepository);
    }

    @Test
    void categoriaInexistenteERejeitada() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30", item(10L, "250", G))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("categoria");
        verify(receitaRepository, never()).save(any());
    }

    @Test
    void unidadeIncompativelComOIngredienteERejeitada() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(ovos));

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30", item(20L, "50", G))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não é compatível");
        verify(receitaRepository, never()).save(any());
    }

    @Test
    void ingredienteRepetidoERejeitado() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30",
                item(10L, "250", G), item(10L, "100", G))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("mais de uma vez");
    }

    @Test
    void ingredienteInexistenteERejeitado() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha));

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30",
                item(10L, "250", G), item(99L, "1", UN))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("99");
    }

    @Test
    void ingredienteDesativadoNaoPodeSerAdicionado() {
        farinha.setAtivo(false);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha));

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30", item(10L, "250", G))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("desativado");
    }

    @Test
    void atualizarSincronizaItensERecalcula() {
        Receita receita = receitaExistente();   // farinha 250 g + ovos 2 un
        when(receitaRepository.findComItensById(5L)).thenReturn(Optional.of(receita));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha, leite));

        // farinha passa para 500 g, ovos saem, leite (1 L) entra; margem 50%
        Receita atualizada = receitaService.atualizar(5L, requisicao(2, "50",
                item(10L, "500", G),     // 4,00
                item(30L, "1", L)));     // 5,00

        assertThat(atualizada.getItens()).extracting(i -> i.getIngrediente().getNome())
                .containsExactlyInAnyOrder("Farinha", "Leite");
        assertThat(atualizada.getCustoTotal()).isEqualByComparingTo("9.00");
        assertThat(atualizada.getCustoPorPorcao()).isEqualByComparingTo("4.50");
        assertThat(atualizada.getPrecoVendaSugerido()).isEqualByComparingTo("18.00");
        assertThat(atualizada.getLucroEstimado()).isEqualByComparingTo("9.00");
        assertThat(atualizada.getPorcoes()).isEqualTo(2);
    }

    @Test
    void ingredienteDesativadoQueJaEstavaNaReceitaPodeContinuar() {
        Receita receita = receitaExistente();
        ovos.setAtivo(false);
        when(receitaRepository.findComItensById(5L)).thenReturn(Optional.of(receita));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha, ovos));

        Receita atualizada = receitaService.atualizar(5L, requisicao(4, "30",
                item(10L, "250", G), item(20L, "3", UN)));

        assertThat(atualizada.getCustoTotal()).isEqualByComparingTo("5.00");   // 2,00 + 3,00
    }

    @Test
    void recalculaReceitasQuandoOPrecoDoIngredienteMuda() {
        Receita receita = receitaExistente();   // custo inicial 4,00
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("4.00");

        farinha.setPrecoCompra(bd("12.00"));    // farinha 250 g passa a custar 3,00
        when(receitaRepository.findByIngredienteId(10L)).thenReturn(List.of(receita));

        int recalculadas = receitaService.recalcularPorIngrediente(10L);

        assertThat(recalculadas).isEqualTo(1);
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("5.00");
        assertThat(receita.getPrecoVendaSugerido()).isEqualByComparingTo("7.1429");   // 5 / 0,70
    }

    // ---------- auxiliares ----------

    @Test
    void itemEmMedidaCaseiraUsaAEquivalenciaCadastrada() {
        MedidaCaseira xicara = comId(new MedidaCaseira(farinha, "xícara (chá)", bd("120"), G), 50L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha, ovos));
        when(medidaCaseiraRepository.findAllById(any())).thenReturn(List.of(xicara));
        when(receitaRepository.save(any(Receita.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Receita receita = receitaService.criar(requisicao(4, "30",
                new ItemReceitaRequest(10L, bd("2"), null, 50L),   // 2 x 120 g = 240 g -> 8,00 x 0,24 = 1,92
                item(20L, "2", UN)));                                // 2,00

        ReceitaIngrediente itemFarinha = receita.getItens().get(0);
        assertThat(itemFarinha.getMedida()).isSameAs(xicara);
        assertThat(itemFarinha.getQuantidade()).isEqualByComparingTo("2");
        assertThat(itemFarinha.getUnidadeMedida()).isEqualTo(G);
        assertThat(itemFarinha.getQuantidadeEquivalente()).isEqualByComparingTo("240");
        assertThat(itemFarinha.getCusto()).isEqualByComparingTo("1.92");
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("3.92");
    }

    @Test
    void medidaDeOutroIngredienteERejeitada() {
        MedidaCaseira xicaraDeLeite = comId(new MedidaCaseira(leite, "xícara (chá)", bd("240"), UnidadeMedida.ML), 60L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha));
        when(medidaCaseiraRepository.findAllById(any())).thenReturn(List.of(xicaraDeLeite));

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30",
                new ItemReceitaRequest(10L, bd("1"), null, 60L))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não pertence");
        verify(receitaRepository, never()).save(any());
    }

    @Test
    void itemSemUnidadeESemMedidaERejeitado() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha));

        assertThatThrownBy(() -> receitaService.criar(requisicao(4, "30",
                new ItemReceitaRequest(10L, bd("1"), null, null))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Informe a unidade");
    }

    @Test
    void editarTrocaMedidaCaseiraPorUnidade() {
        MedidaCaseira xicara = comId(new MedidaCaseira(farinha, "xícara (chá)", bd("120"), G), 50L);
        Receita receita = comId(new Receita("Bolo", bolos, 4, bd("30")), 5L);
        receita.adicionarItem(new ReceitaIngrediente(farinha, bd("2"), xicara));
        receitaService.aplicarCalculo(receita);
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("1.92");

        when(receitaRepository.findComItensById(5L)).thenReturn(Optional.of(receita));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(bolos));
        when(ingredienteRepository.findAllById(any())).thenReturn(List.of(farinha));

        receitaService.atualizar(5L, requisicao(4, "30", item(10L, "500", G)));

        ReceitaIngrediente itemFarinha = receita.getItens().get(0);
        assertThat(itemFarinha.getMedida()).isNull();
        assertThat(itemFarinha.getUnidadeMedida()).isEqualTo(G);
        assertThat(receita.getCustoTotal()).isEqualByComparingTo("4.00");
    }

    @Test
    void naoExcluiReceitaComProducoes() {
        Receita receita = receitaExistente();
        when(receitaRepository.findById(5L)).thenReturn(Optional.of(receita));
        when(producaoRepository.countByReceitaId(5L)).thenReturn(2L);

        assertThatThrownBy(() -> receitaService.excluir(5L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("produção");
        verify(receitaRepository, never()).delete(any());
    }

    @Test
    void naoExcluiReceitaComVendas() {
        Receita receita = receitaExistente();
        when(receitaRepository.findById(5L)).thenReturn(Optional.of(receita));
        when(producaoRepository.countByReceitaId(5L)).thenReturn(0L);
        when(vendaRepository.countByReceitaId(5L)).thenReturn(3L);

        assertThatThrownBy(() -> receitaService.excluir(5L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("venda");
        verify(receitaRepository, never()).delete(any());
    }

    /** Receita de 4 porções e margem 30%, com farinha 250 g e ovos 2 un (custo 4,00). */
    private Receita receitaExistente() {
        Receita receita = comId(new Receita("Bolo", bolos, 4, bd("30")), 5L);
        receita.adicionarItem(new ReceitaIngrediente(farinha, bd("250"), G));
        receita.adicionarItem(new ReceitaIngrediente(ovos, bd("2"), UN));
        receitaService.aplicarCalculo(receita);
        return receita;
    }

    private static ReceitaRequest requisicao(int porcoes, String margem, ItemReceitaRequest... itens) {
        return new ReceitaRequest("Bolo", "Bolo simples", "Misture e asse.", 1L, porcoes, bd(margem),
                null, List.of(itens));
    }

    private static ItemReceitaRequest item(Long ingredienteId, String quantidade, UnidadeMedida unidade) {
        return new ItemReceitaRequest(ingredienteId, bd(quantidade), unidade);
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }
}
