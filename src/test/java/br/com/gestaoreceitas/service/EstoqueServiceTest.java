package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.EntradaEstoqueRequest;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MovimentacaoEstoque;
import br.com.gestaoreceitas.model.TipoMovimentacao;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MovimentacaoEstoqueRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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

/** Testes unitários (Mockito) das movimentações de estoque. */
@ExtendWith(MockitoExtension.class)
class EstoqueServiceTest {

    @Mock
    private IngredienteRepository ingredienteRepository;

    @Mock
    private MovimentacaoEstoqueRepository movimentacaoRepository;

    private EstoqueService estoqueService;

    @BeforeEach
    void preparar() {
        estoqueService = new EstoqueService(ingredienteRepository, movimentacaoRepository, new CalculoCustoService());
    }

    @Test
    void entradaEmGramasSomaAoEstoqueEmQuilos() {
        Ingrediente farinha = farinha("2");
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class))).thenAnswer(i -> i.getArgument(0));

        MovimentacaoEstoque m = estoqueService.registrarEntrada(1L,
                new EntradaEstoqueRequest(new BigDecimal("500"), UnidadeMedida.G, "  compra  "));

        assertThat(m.getTipo()).isEqualTo(TipoMovimentacao.ENTRADA);
        assertThat(m.getQuantidade()).isEqualByComparingTo("0.5");
        assertThat(m.getUnidadeMedida()).isEqualTo(UnidadeMedida.KG);
        assertThat(m.getEstoqueResultante()).isEqualByComparingTo("2.5");
        assertThat(m.getObservacao()).isEqualTo("compra");
        assertThat(farinha.getEstoqueAtual()).isEqualByComparingTo("2.5");
    }

    @Test
    void entradaSemEstoqueAnteriorComecaDoZero() {
        Ingrediente farinha = farinha(null);
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class))).thenAnswer(i -> i.getArgument(0));

        estoqueService.registrarEntrada(1L, new EntradaEstoqueRequest(BigDecimal.ONE, UnidadeMedida.KG, null));

        assertThat(farinha.getEstoqueAtual()).isEqualByComparingTo("1");
    }

    @Test
    void entradaEmUnidadeIncompativelERejeitada() {
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha("2")));

        assertThatThrownBy(() -> estoqueService.registrarEntrada(1L,
                new EntradaEstoqueRequest(BigDecimal.ONE, UnidadeMedida.L, null)))
                .isInstanceOf(RegraNegocioException.class);
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void definirEstoqueRegistraAjusteComADiferenca() {
        Ingrediente farinha = farinha("5");
        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class))).thenAnswer(i -> i.getArgument(0));

        estoqueService.definirEstoque(farinha, new BigDecimal("3"), "Ajuste");

        ArgumentCaptor<MovimentacaoEstoque> captor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
        verify(movimentacaoRepository).save(captor.capture());
        assertThat(captor.getValue().getTipo()).isEqualTo(TipoMovimentacao.AJUSTE);
        assertThat(captor.getValue().getQuantidade()).isEqualByComparingTo("-2");
        assertThat(farinha.getEstoqueAtual()).isEqualByComparingTo("3");
    }

    @Test
    void definirOMesmoEstoqueNaoGeraMovimentacao() {
        Ingrediente farinha = farinha("5");

        estoqueService.definirEstoque(farinha, new BigDecimal("5.000"), "Ajuste");

        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void estoqueVazioDeixaDeControlarSemMovimentacao() {
        Ingrediente farinha = farinha("5");

        estoqueService.definirEstoque(farinha, null, "Ajuste");

        assertThat(farinha.getEstoqueAtual()).isNull();
        verify(movimentacaoRepository, never()).save(any());
    }

    private static Ingrediente farinha(String estoque) {
        Ingrediente farinha = new Ingrediente("Farinha", UnidadeMedida.KG, new BigDecimal("5.00"), BigDecimal.ONE, true);
        farinha.setEstoqueAtual(estoque == null ? null : new BigDecimal(estoque));
        return farinha;
    }
}
