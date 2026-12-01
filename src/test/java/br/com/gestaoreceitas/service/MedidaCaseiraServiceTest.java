package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.MedidaCaseiraRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MedidaCaseiraRepository;
import br.com.gestaoreceitas.repository.ReceitaIngredienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) das medidas caseiras. */
@ExtendWith(MockitoExtension.class)
class MedidaCaseiraServiceTest {

    @Mock
    private MedidaCaseiraRepository medidaCaseiraRepository;

    @Mock
    private IngredienteRepository ingredienteRepository;

    @Mock
    private ReceitaIngredienteRepository receitaIngredienteRepository;

    @InjectMocks
    private MedidaCaseiraService medidaCaseiraService;

    @Test
    void criaMedidaComNomeNormalizado() {
        Ingrediente farinha = farinha();
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha));
        when(medidaCaseiraRepository.existsByIngredienteIdAndNomeIgnoreCase(1L, "xícara (chá)")).thenReturn(false);
        when(medidaCaseiraRepository.save(any(MedidaCaseira.class))).thenAnswer(i -> i.getArgument(0));

        MedidaCaseira medida = medidaCaseiraService.criar(1L, requisicao("  xícara   (chá) ", "120", UnidadeMedida.G));

        assertThat(medida.getNome()).isEqualTo("xícara (chá)");
        assertThat(medida.getIngrediente()).isSameAs(farinha);
        assertThat(medida.getQuantidade()).isEqualByComparingTo("120");
        assertThat(medida.getUnidadeMedida()).isEqualTo(UnidadeMedida.G);
        assertThat(medida.equivalente(new BigDecimal("2.5"))).isEqualByComparingTo("300");
    }

    @Test
    void naoCriaMedidaDuplicadaNoMesmoIngrediente() {
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha()));
        when(medidaCaseiraRepository.existsByIngredienteIdAndNomeIgnoreCase(1L, "Xícara")).thenReturn(true);

        assertThatThrownBy(() -> medidaCaseiraService.criar(1L, requisicao("Xícara", "120", UnidadeMedida.G)))
                .isInstanceOf(RecursoDuplicadoException.class);
        verify(medidaCaseiraRepository, never()).save(any());
    }

    @Test
    void naoCriaMedidaEmUnidadeDeOutraGrandeza() {
        when(ingredienteRepository.findById(1L)).thenReturn(Optional.of(farinha()));
        when(medidaCaseiraRepository.existsByIngredienteIdAndNomeIgnoreCase(1L, "xícara")).thenReturn(false);

        assertThatThrownBy(() -> medidaCaseiraService.criar(1L, requisicao("xícara", "240", UnidadeMedida.ML)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("g ou kg");
        verify(medidaCaseiraRepository, never()).save(any());
    }

    @Test
    void ingredienteInexistente() {
        when(ingredienteRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> medidaCaseiraService.criar(9L, requisicao("xícara", "120", UnidadeMedida.G)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void naoExcluiMedidaUsadaEmReceita() {
        MedidaCaseira xicara = medida(farinha(), 5L);
        when(medidaCaseiraRepository.findById(5L)).thenReturn(Optional.of(xicara));
        when(receitaIngredienteRepository.countByMedidaId(5L)).thenReturn(1L);

        assertThatThrownBy(() -> medidaCaseiraService.excluir(1L, 5L))
                .isInstanceOf(ConflitoException.class);
        verify(medidaCaseiraRepository, never()).delete(any());
    }

    @Test
    void excluiMedidaSemUso() {
        MedidaCaseira xicara = medida(farinha(), 5L);
        when(medidaCaseiraRepository.findById(5L)).thenReturn(Optional.of(xicara));
        when(receitaIngredienteRepository.countByMedidaId(5L)).thenReturn(0L);

        medidaCaseiraService.excluir(1L, 5L);

        verify(medidaCaseiraRepository).delete(xicara);
    }

    @Test
    void naoExcluiMedidaPeloIngredienteErrado() {
        when(medidaCaseiraRepository.findById(5L)).thenReturn(Optional.of(medida(farinha(), 5L)));

        assertThatThrownBy(() -> medidaCaseiraService.excluir(2L, 5L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(medidaCaseiraRepository, never()).delete(any());
    }

    private static Ingrediente farinha() {
        Ingrediente farinha = new Ingrediente("Farinha de trigo", UnidadeMedida.KG, new BigDecimal("8.00"),
                BigDecimal.ONE, true);
        ReflectionTestUtils.setField(farinha, "id", 1L);
        return farinha;
    }

    private static MedidaCaseira medida(Ingrediente ingrediente, Long id) {
        MedidaCaseira medida = new MedidaCaseira(ingrediente, "xícara (chá)", new BigDecimal("120"), UnidadeMedida.G);
        ReflectionTestUtils.setField(medida, "id", id);
        return medida;
    }

    private static MedidaCaseiraRequest requisicao(String nome, String quantidade, UnidadeMedida unidade) {
        return new MedidaCaseiraRequest(nome, new BigDecimal(quantidade), unidade);
    }
}
