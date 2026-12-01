package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.IngredienteRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaIngredienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) das regras de ingredientes. */
@ExtendWith(MockitoExtension.class)
class IngredienteServiceTest {

    @Mock
    private IngredienteRepository ingredienteRepository;

    @Mock
    private ReceitaIngredienteRepository receitaIngredienteRepository;

    @Mock
    private ReceitaService receitaService;

    @Mock
    private HistoricoPrecoService historicoPrecoService;

    @Mock
    private MedidaCaseiraService medidaCaseiraService;

    @Mock
    private EstoqueService estoqueService;

    @InjectMocks
    private IngredienteService ingredienteService;

    @Test
    void criaIngredienteComoCadastroDoUsuario() {
        when(ingredienteRepository.existsByNomeIgnoreCase("Farinha integral")).thenReturn(false);
        when(ingredienteRepository.save(any(Ingrediente.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Ingrediente criado = ingredienteService.criar(
                requisicao(" Farinha integral ", UnidadeMedida.KG, "8.00", "1"));

        assertThat(criado.getNome()).isEqualTo("Farinha integral");
        assertThat(criado.isPreCadastrado()).isFalse();
        assertThat(criado.isAtivo()).isTrue();
        assertThat(criado.getPrecoCompra()).isEqualByComparingTo("8.00");
        verify(historicoPrecoService).registrar(criado);
        verify(estoqueService).definirEstoque(criado, null, "Estoque inicial");
    }

    @Test
    void naoCriaIngredienteDuplicado() {
        when(ingredienteRepository.existsByNomeIgnoreCase("Ovos")).thenReturn(true);

        assertThatThrownBy(() -> ingredienteService.criar(requisicao("Ovos", UnidadeMedida.UN, "13.90", "12")))
                .isInstanceOf(RecursoDuplicadoException.class);
        verify(ingredienteRepository, never()).save(any());
    }

    @Test
    void naoTrocaParaUnidadeIncompativelSeUsadoEmReceitas() {
        Ingrediente farinha = farinhaEmKg();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(ingredienteRepository.existsByNomeIgnoreCaseAndIdNot("Farinha de trigo", 1L)).thenReturn(false);
        when(receitaIngredienteRepository.countByIngredienteId(1L)).thenReturn(2L);

        assertThatThrownBy(() -> ingredienteService.atualizar(1L,
                requisicao("Farinha de trigo", UnidadeMedida.L, "8.00", "1")))
                .isInstanceOf(ConflitoException.class);
        assertThat(farinha.getUnidadeMedida()).isEqualTo(UnidadeMedida.KG);
        verify(receitaService, never()).recalcularPorIngrediente(any());
    }

    @Test
    void trocaParaUnidadeCompativelMesmoUsadoEmReceitas() {
        Ingrediente farinha = farinhaEmKg();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(ingredienteRepository.existsByNomeIgnoreCaseAndIdNot("Farinha de trigo", 1L)).thenReturn(false);
        when(historicoPrecoService.precoMudou(any(), any(), any(), any())).thenReturn(true);

        Ingrediente atualizado = ingredienteService.atualizar(1L,
                requisicao("Farinha de trigo", UnidadeMedida.G, "4.50", "500"));

        assertThat(atualizado.getUnidadeMedida()).isEqualTo(UnidadeMedida.G);
        assertThat(atualizado.getPrecoCompra()).isEqualByComparingTo("4.50");
        assertThat(atualizado.getQuantidadeCompra()).isEqualByComparingTo("500");
        verify(receitaService).recalcularPorIngrediente(1L);
        verify(historicoPrecoService).registrar(farinha);
    }

    @Test
    void atualizarSemMudarOPrecoNaoGeraHistorico() {
        Ingrediente farinha = farinhaEmKg();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(ingredienteRepository.existsByNomeIgnoreCaseAndIdNot("Farinha especial", 1L)).thenReturn(false);
        when(historicoPrecoService.precoMudou(any(), any(), any(), any())).thenReturn(false);

        ingredienteService.atualizar(1L, requisicao("Farinha especial", UnidadeMedida.KG, "8.00", "1"));

        verify(historicoPrecoService, never()).registrar(any());
    }

    @Test
    void excluirApagaOHistoricoDoIngrediente() {
        Ingrediente farinha = farinhaEmKg();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(receitaIngredienteRepository.countByIngredienteId(1L)).thenReturn(0L);

        ingredienteService.excluir(1L);

        verify(historicoPrecoService).excluirDoIngrediente(1L);
        verify(medidaCaseiraService).excluirDoIngrediente(1L);
        verify(estoqueService).excluirDoIngrediente(1L);
        verify(ingredienteRepository).delete(farinha);
    }

    @Test
    void naoMudaDeGrandezaSeTemMedidasCaseiras() {
        Ingrediente farinha = farinhaEmKg();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(ingredienteRepository.existsByNomeIgnoreCaseAndIdNot("Farinha de trigo", 1L)).thenReturn(false);
        when(receitaIngredienteRepository.countByIngredienteId(1L)).thenReturn(0L);
        when(medidaCaseiraService.contarDoIngrediente(1L)).thenReturn(2L);

        assertThatThrownBy(() -> ingredienteService.atualizar(1L,
                requisicao("Farinha de trigo", UnidadeMedida.UN, "8.00", "1")))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("medida");
        assertThat(farinha.getUnidadeMedida()).isEqualTo(UnidadeMedida.KG);
    }

    @Test
    void naoExcluiIngredienteUsadoEmReceitas() {
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinhaEmKg()));
        when(receitaIngredienteRepository.countByIngredienteId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> ingredienteService.excluir(1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("Desative");
        verify(ingredienteRepository, never()).delete(any());
        verify(historicoPrecoService, never()).excluirDoIngrediente(any());
    }

    @Test
    void desativaEReativaIngrediente() {
        Ingrediente farinha = farinhaEmKg();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));

        assertThat(ingredienteService.desativar(1L).isAtivo()).isFalse();
        assertThat(ingredienteService.reativar(1L).isAtivo()).isTrue();
    }

    private static Ingrediente farinhaEmKg() {
        return new Ingrediente("Farinha de trigo", UnidadeMedida.KG, new BigDecimal("8.00"), BigDecimal.ONE, true);
    }

    private static IngredienteRequest requisicao(String nome, UnidadeMedida unidade, String preco, String quantidade) {
        return new IngredienteRequest(nome, unidade, new BigDecimal(preco), new BigDecimal(quantidade), null);
    }
}
