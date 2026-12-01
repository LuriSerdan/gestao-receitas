package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.NecessidadeResponse;
import br.com.gestaoreceitas.dto.ProducaoRequest;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.Producao;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.repository.ProducaoRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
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
import static br.com.gestaoreceitas.model.UnidadeMedida.UN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) do registro de produção e da baixa de estoque. */
@ExtendWith(MockitoExtension.class)
class ProducaoServiceTest {

    @Mock
    private ProducaoRepository producaoRepository;

    @Mock
    private ReceitaRepository receitaRepository;

    @Mock
    private EstoqueService estoqueService;

    private ProducaoService producaoService;

    private Ingrediente farinha;   // R$ 8,00/kg
    private Ingrediente ovos;      // R$ 12,00 a dúzia
    private Receita bolo;          // 2 xícaras de farinha (120 g cada) + 3 ovos, 8 porções

    @BeforeEach
    void preparar() {
        CalculoCustoService calculo = new CalculoCustoService();
        producaoService = new ProducaoService(producaoRepository, receitaRepository, estoqueService, calculo);

        farinha = new Ingrediente("Farinha", KG, new BigDecimal("8.00"), BigDecimal.ONE, true);
        ReflectionTestUtils.setField(farinha, "id", 10L);
        ovos = new Ingrediente("Ovos", UN, new BigDecimal("12.00"), new BigDecimal("12"), true);
        ReflectionTestUtils.setField(ovos, "id", 20L);

        MedidaCaseira xicara = new MedidaCaseira(farinha, "xícara", new BigDecimal("120"), G);
        bolo = new Receita("Bolo", new Categoria("Bolos", null), 8, new BigDecimal("30"));
        ReflectionTestUtils.setField(bolo, "id", 5L);
        bolo.adicionarItem(new ReceitaIngrediente(farinha, new BigDecimal("2"), xicara));
        bolo.adicionarItem(new ReceitaIngrediente(ovos, new BigDecimal("3"), UN));
        bolo.setCustoTotal(new BigDecimal("4.92"));   // 1,92 + 3,00
    }

    @Test
    void necessidadesConvertemMedidaEMultiplicamPelosLotes() {
        farinha.setEstoqueAtual(new BigDecimal("1"));
        ovos.setEstoqueAtual(new BigDecimal("4"));
        when(receitaRepository.findComItensById(5L)).thenReturn(Optional.of(bolo));

        List<NecessidadeResponse> lista = producaoService.necessidades(5L, 2);

        // farinha: 2 x 120 g x 2 lotes = 480 g = 0,48 kg
        assertThat(lista.get(0).necessario()).isEqualByComparingTo("0.48");
        assertThat(lista.get(0).unidadeSigla()).isEqualTo("kg");
        assertThat(lista.get(0).suficiente()).isTrue();
        // ovos: 3 x 2 = 6, há 4
        assertThat(lista.get(1).necessario()).isEqualByComparingTo("6");
        assertThat(lista.get(1).suficiente()).isFalse();
    }

    @Test
    void registraProducaoEBaixaOEstoque() {
        farinha.setEstoqueAtual(new BigDecimal("1"));
        ovos.setEstoqueAtual(new BigDecimal("12"));
        when(receitaRepository.findComItensById(5L)).thenReturn(Optional.of(bolo));
        when(producaoRepository.save(any(Producao.class))).thenAnswer(i -> i.getArgument(0));

        Producao producao = producaoService.registrar(new ProducaoRequest(5L, 2, null, " festa "));

        assertThat(producao.getLotes()).isEqualTo(2);
        assertThat(producao.getPorcoes()).isEqualTo(16);
        assertThat(producao.getCustoTotal()).isEqualByComparingTo("9.84");
        assertThat(producao.getDataProducao()).isEqualTo(ProducaoService.hoje());
        assertThat(producao.getObservacao()).isEqualTo("festa");
        verify(estoqueService).baixarPorProducao(eq(farinha), argThat(q -> q.compareTo(new BigDecimal("0.48")) == 0),
                eq(producao));
        verify(estoqueService).baixarPorProducao(eq(ovos), argThat(q -> q.compareTo(new BigDecimal("6")) == 0),
                eq(producao));
    }

    @Test
    void estoqueInsuficienteImpedeAProducao() {
        farinha.setEstoqueAtual(new BigDecimal("0.2"));
        ovos.setEstoqueAtual(null);
        when(receitaRepository.findComItensById(5L)).thenReturn(Optional.of(bolo));

        assertThatThrownBy(() -> producaoService.registrar(new ProducaoRequest(5L, 1, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Farinha (precisa de 0,24 kg, há 0,2 kg)")
                .hasMessageContaining("Ovos");
        verify(producaoRepository, never()).save(any());
        verifyNoInteractions(estoqueService);
    }

    @Test
    void dataNoFuturoERejeitada() {
        assertThatThrownBy(() -> producaoService.registrar(
                new ProducaoRequest(5L, 1, ProducaoService.hoje().plusDays(1), null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("futuro");
        verifyNoInteractions(receitaRepository, producaoRepository, estoqueService);
    }

    @Test
    void lotesInvalidosSaoRejeitados() {
        assertThatThrownBy(() -> producaoService.necessidades(5L, 0)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> producaoService.registrar(new ProducaoRequest(5L, 1001, null, null)))
                .isInstanceOf(RegraNegocioException.class);
    }
}
