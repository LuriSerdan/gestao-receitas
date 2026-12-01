package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.HistoricoPrecoResponse;
import br.com.gestaoreceitas.model.Grandeza;
import br.com.gestaoreceitas.model.HistoricoPreco;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.HistoricoPrecoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoricoPrecoServiceTest {

    @Mock
    private HistoricoPrecoRepository repository;

    private HistoricoPrecoService service;

    @BeforeEach
    void preparar() {
        service = new HistoricoPrecoService(repository, new CalculoCustoService());
    }

    private static Ingrediente ingrediente(UnidadeMedida unidade, String preco, String quantidade) {
        return new Ingrediente("Teste", unidade, new BigDecimal(preco), new BigDecimal(quantidade), false);
    }

    @Test
    void precoDeReferenciaConverteParaKgLitroOuUnidade() {
        assertThat(service.precoReferencia(new BigDecimal("3.00"), new BigDecimal("500"), UnidadeMedida.G))
                .isEqualByComparingTo("6.00");
        assertThat(service.precoReferencia(new BigDecimal("4.50"), new BigDecimal("2"), UnidadeMedida.KG))
                .isEqualByComparingTo("2.25");
        assertThat(service.precoReferencia(new BigDecimal("2.00"), new BigDecimal("250"), UnidadeMedida.ML))
                .isEqualByComparingTo("8.00");
        assertThat(service.precoReferencia(new BigDecimal("18.00"), new BigDecimal("12"), UnidadeMedida.UN))
                .isEqualByComparingTo("1.50");
    }

    @Test
    void variacaoPercentual() {
        assertThat(HistoricoPrecoService.variacao(new BigDecimal("5.00"), new BigDecimal("6.00")))
                .isEqualByComparingTo("20");
        assertThat(HistoricoPrecoService.variacao(new BigDecimal("8.00"), new BigDecimal("6.00")))
                .isEqualByComparingTo("-25");
        assertThat(HistoricoPrecoService.variacao(null, BigDecimal.ONE)).isNull();
        assertThat(HistoricoPrecoService.variacao(BigDecimal.ZERO, BigDecimal.ONE)).isNull();
    }

    @Test
    void unidadeDeReferenciaPorGrandeza() {
        assertThat(HistoricoPrecoService.unidadeReferencia(Grandeza.MASSA)).isEqualTo(UnidadeMedida.KG);
        assertThat(HistoricoPrecoService.unidadeReferencia(Grandeza.VOLUME)).isEqualTo(UnidadeMedida.L);
        assertThat(HistoricoPrecoService.unidadeReferencia(Grandeza.UNIDADE)).isEqualTo(UnidadeMedida.UN);
    }

    @Test
    void detectaMudancaDePrecoQuantidadeOuUnidade() {
        Ingrediente farinha = ingrediente(UnidadeMedida.KG, "5.00", "1");

        assertThat(service.precoMudou(farinha, new BigDecimal("5.0"), new BigDecimal("1.000"), UnidadeMedida.KG))
                .isFalse();
        assertThat(service.precoMudou(farinha, new BigDecimal("5.50"), BigDecimal.ONE, UnidadeMedida.KG)).isTrue();
        assertThat(service.precoMudou(farinha, new BigDecimal("5.00"), new BigDecimal("2"), UnidadeMedida.KG))
                .isTrue();
        assertThat(service.precoMudou(farinha, new BigDecimal("5.00"), BigDecimal.ONE, UnidadeMedida.G)).isTrue();
    }

    @Test
    void listaComVariacaoEmRelacaoAoRegistroAnterior() {
        Ingrediente farinha = ingrediente(UnidadeMedida.KG, "5.00", "1");
        HistoricoPreco primeiro = new HistoricoPreco(farinha);
        farinha.setUnidadeMedida(UnidadeMedida.G);
        farinha.setPrecoCompra(new BigDecimal("3.00"));
        farinha.setQuantidadeCompra(new BigDecimal("500"));
        HistoricoPreco segundo = new HistoricoPreco(farinha);
        when(repository.findByIngredienteIdOrderByDataRegistroAscIdAsc(1L)).thenReturn(List.of(primeiro, segundo));

        List<HistoricoPrecoResponse> lista = service.listar(1L);

        assertThat(lista).hasSize(2);
        assertThat(lista.get(0).precoReferencia()).isEqualByComparingTo("5.00");
        assertThat(lista.get(0).unidadeReferencia()).isEqualTo("kg");
        assertThat(lista.get(0).variacaoPercentual()).isNull();
        assertThat(lista.get(1).precoReferencia()).isEqualByComparingTo("6.00");
        assertThat(lista.get(1).unidadeSigla()).isEqualTo("g");
        assertThat(lista.get(1).variacaoPercentual()).isEqualByComparingTo("20.00");
    }

    @Test
    void naoComparaRegistrosDeGrandezasDiferentes() {
        Ingrediente item = ingrediente(UnidadeMedida.KG, "10.00", "1");
        HistoricoPreco emKg = new HistoricoPreco(item);
        item.setUnidadeMedida(UnidadeMedida.UN);
        item.setQuantidadeCompra(new BigDecimal("4"));
        HistoricoPreco emUnidade = new HistoricoPreco(item);
        when(repository.findByIngredienteIdOrderByDataRegistroAscIdAsc(2L)).thenReturn(List.of(emKg, emUnidade));

        List<HistoricoPrecoResponse> lista = service.listar(2L);

        assertThat(lista.get(1).unidadeReferencia()).isEqualTo("un");
        assertThat(lista.get(1).variacaoPercentual()).isNull();
    }

    @Test
    void registraSomenteIngredientesSemHistorico() {
        when(repository.findIngredientesSemHistorico()).thenReturn(List.of(
                ingrediente(UnidadeMedida.KG, "5.00", "1"), ingrediente(UnidadeMedida.UN, "12.00", "12")));
        when(repository.save(any(HistoricoPreco.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        assertThat(service.registrarFaltantes()).isEqualTo(2);
        verify(repository, times(2)).save(any(HistoricoPreco.class));
    }
}
