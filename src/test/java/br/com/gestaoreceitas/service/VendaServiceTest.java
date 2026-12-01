package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.ResumoVendasResponse;
import br.com.gestaoreceitas.dto.VendaRequest;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.Venda;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import br.com.gestaoreceitas.repository.VendaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) das vendas e do faturamento real. */
@ExtendWith(MockitoExtension.class)
class VendaServiceTest {

    @Mock
    private VendaRepository vendaRepository;

    @Mock
    private ReceitaRepository receitaRepository;

    @InjectMocks
    private VendaService vendaService;

    private Receita bolo;    // 8 porções, custo R$ 20,00 (R$ 2,50/porção), preço sugerido R$ 40,00 (R$ 5,00/porção)
    private Receita torta;   // 4 porções, custo R$ 12,00 (R$ 3,00/porção)

    @BeforeEach
    void preparar() {
        bolo = receita(1L, "Bolo", 8, "20.00", "2.50", "40.00");
        torta = receita(2L, "Torta", 4, "12.00", "3.00", "24.00");
    }

    @Test
    void semPrecoUsaOSugeridoPorPorcao() {
        when(receitaRepository.findById(1L)).thenReturn(Optional.of(bolo));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(i -> i.getArgument(0));

        Venda venda = vendaService.registrar(new VendaRequest(1L, null, 3, null, "  balcão "));

        assertThat(venda.getPrecoUnitario()).isEqualByComparingTo("5.00");
        assertThat(venda.getCustoUnitario()).isEqualByComparingTo("2.50");
        assertThat(venda.getValorTotal()).isEqualByComparingTo("15.00");
        assertThat(venda.getCustoTotal()).isEqualByComparingTo("7.50");
        assertThat(venda.getLucro()).isEqualByComparingTo("7.50");
        assertThat(venda.getDataVenda()).isEqualTo(Datas.hoje());
        assertThat(venda.getObservacao()).isEqualTo("balcão");
    }

    @Test
    void precoInformadoPodeGerarPrejuizo() {
        when(receitaRepository.findById(1L)).thenReturn(Optional.of(bolo));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(i -> i.getArgument(0));

        Venda venda = vendaService.registrar(new VendaRequest(1L, LocalDate.of(2026, 1, 10), 2,
                new BigDecimal("2.00"), null));

        assertThat(venda.getValorTotal()).isEqualByComparingTo("4.00");
        assertThat(venda.getLucro()).isEqualByComparingTo("-1.00");
    }

    @Test
    void dataNoFuturoERejeitada() {
        assertThatThrownBy(() -> vendaService.registrar(new VendaRequest(1L, Datas.hoje().plusDays(1), 1, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("futuro");
        verifyNoInteractions(receitaRepository);
        verify(vendaRepository, never()).save(any());
    }

    @Test
    void periodoInvertidoERejeitado() {
        assertThatThrownBy(() -> vendaService.resumo(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void resumoSomaPorDiaEPorReceita() {
        LocalDate dia1 = LocalDate.of(2026, 3, 1);
        LocalDate dia2 = LocalDate.of(2026, 3, 2);
        List<Venda> vendas = List.of(
                new Venda(torta, dia2, 4, new BigDecimal("6.00"), null),   // 24,00 - 12,00 = 12,00
                new Venda(bolo, dia2, 2, new BigDecimal("5.00"), null),    // 10,00 -  5,00 =  5,00
                new Venda(bolo, dia1, 6, new BigDecimal("5.00"), null));   // 30,00 - 15,00 = 15,00
        when(vendaRepository.buscarPorPeriodo(dia1, dia2)).thenReturn(vendas);

        ResumoVendasResponse r = vendaService.resumo(dia1, dia2);

        assertThat(r.quantidadeVendas()).isEqualTo(3);
        assertThat(r.porcoesVendidas()).isEqualTo(12);
        assertThat(r.faturamento()).isEqualByComparingTo("64.00");
        assertThat(r.custo()).isEqualByComparingTo("32.00");
        assertThat(r.lucro()).isEqualByComparingTo("32.00");
        assertThat(r.margemReal()).isEqualByComparingTo("50.00");

        assertThat(r.porDia()).extracting(ResumoVendasResponse.Dia::data).containsExactly(dia1, dia2);
        assertThat(r.porDia().get(1).faturamento()).isEqualByComparingTo("34.00");

        assertThat(r.porReceita()).extracting(ResumoVendasResponse.PorReceita::receitaNome)
                .containsExactly("Bolo", "Torta");
        assertThat(r.porReceita().get(0).porcoes()).isEqualTo(8);
        assertThat(r.porReceita().get(0).faturamento()).isEqualByComparingTo("40.00");
    }

    @Test
    void resumoSemVendas() {
        when(vendaRepository.buscarPorPeriodo(null, null)).thenReturn(List.of());

        ResumoVendasResponse r = vendaService.resumo(null, null);

        assertThat(r.faturamento()).isEqualByComparingTo("0");
        assertThat(r.margemReal()).isNull();
        assertThat(r.porDia()).isEmpty();
    }

    private static Receita receita(Long id, String nome, int porcoes, String custo, String custoPorcao,
                                   String preco) {
        Receita receita = new Receita(nome, new Categoria("Bolos", null), porcoes, new BigDecimal("50"));
        ReflectionTestUtils.setField(receita, "id", id);
        receita.setCustoTotal(new BigDecimal(custo));
        receita.setCustoPorPorcao(new BigDecimal(custoPorcao));
        receita.setPrecoVendaSugerido(new BigDecimal(preco));
        return receita;
    }
}
