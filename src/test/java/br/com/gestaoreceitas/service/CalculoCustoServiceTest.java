package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.service.CalculoCustoService.ItemCalculo;
import br.com.gestaoreceitas.service.CalculoCustoService.ResultadoFinanceiro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static br.com.gestaoreceitas.model.UnidadeMedida.G;
import static br.com.gestaoreceitas.model.UnidadeMedida.KG;
import static br.com.gestaoreceitas.model.UnidadeMedida.L;
import static br.com.gestaoreceitas.model.UnidadeMedida.ML;
import static br.com.gestaoreceitas.model.UnidadeMedida.UN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testes unitários dos cálculos financeiros (sem banco e sem Spring). */
class CalculoCustoServiceTest {

    private final CalculoCustoService calculo = new CalculoCustoService();

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    /** Arredondamento de apresentação (2 casas). */
    private static BigDecimal duasCasas(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    @Nested
    @DisplayName("Conversão de unidades")
    class Conversao {

        @ParameterizedTest(name = "{0} {1} = {3} {2}")
        @CsvSource({
                "250,  G,  KG, 0.25",
                "1.5,  KG, G,  1500",
                "1,    G,  KG, 0.001",
                "240,  ML, L,  0.24",
                "2,    L,  ML, 2000",
                "3,    UN, UN, 3",
                "500,  G,  G,  500"
        })
        void converteUnidadesCompativeis(String quantidade, UnidadeMedida de, UnidadeMedida para, String esperado) {
            assertThat(calculo.converter(bd(quantidade), de, para)).isEqualByComparingTo(esperado);
        }

        @ParameterizedTest(name = "{0} -> {1} é rejeitado")
        @CsvSource({"UN, G", "G, UN", "KG, L", "ML, G", "UN, ML"})
        void naoConverteUnidadesIncompativeis(UnidadeMedida de, UnidadeMedida para) {
            assertThatThrownBy(() -> calculo.converter(BigDecimal.ONE, de, para))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("grandezas diferentes");
        }

        @Test
        void quantidadeZeroOuNegativaERejeitada() {
            assertThatThrownBy(() -> calculo.converter(BigDecimal.ZERO, G, KG)).isInstanceOf(RegraNegocioException.class);
            assertThatThrownBy(() -> calculo.converter(bd("-1"), G, KG)).isInstanceOf(RegraNegocioException.class);
        }
    }

    @Nested
    @DisplayName("Custo por ingrediente")
    class CustoItem {

        @Test
        @DisplayName("exemplo do enunciado: 1 kg a R$ 8,00, usando 250 g = R$ 2,00")
        void exemploDoEnunciado() {
            BigDecimal custo = calculo.custoItem(bd("8.00"), bd("1"), KG, bd("250"), G);
            assertThat(custo).isEqualByComparingTo("2.00");
            assertThat(custo.scale()).isEqualTo(CalculoCustoService.ESCALA);
        }

        @Test
        void pacoteDeVariasUnidades() {
            // dúzia de ovos a R$ 13,90; usa 3 ovos = 13,90 x 3 / 12 = 3,475
            assertThat(calculo.custoItem(bd("13.90"), bd("12"), UN, bd("3"), UN)).isEqualByComparingTo("3.4750");
        }

        @Test
        void embalagemEmGramasUsadaEmQuilos() {
            // 200 g de manteiga a R$ 11,90; usa 0,1 kg = 100 g = 5,95
            assertThat(calculo.custoItem(bd("11.90"), bd("200"), G, bd("0.1"), KG)).isEqualByComparingTo("5.95");
        }

        @Test
        void litroUsadoEmMililitros() {
            // 1 L de leite a R$ 5,20; usa 240 ml = 1,248
            assertThat(calculo.custoItem(bd("5.20"), bd("1"), L, bd("240"), ML)).isEqualByComparingTo("1.2480");
        }

        @Test
        void mantemPrecisaoEmQuantidadesPequenas() {
            // 1 kg de sal a R$ 3,20; usa 1 g = 0,0032
            assertThat(calculo.custoItem(bd("3.20"), bd("1"), KG, bd("1"), G)).isEqualByComparingTo("0.0032");
        }

        @Test
        void unidadeIncompativelComACompraERejeitada() {
            // ovos comprados por unidade não podem ser usados em gramas
            assertThatThrownBy(() -> calculo.custoItem(bd("13.90"), bd("12"), UN, bd("50"), G))
                    .isInstanceOf(RegraNegocioException.class);
        }
    }

    @Nested
    @DisplayName("Custo total e por porção")
    class Totais {

        @Test
        void somaOsCustosDosItens() {
            assertThat(calculo.custoTotal(List.of(bd("2.00"), bd("3.475"), bd("1.248"))))
                    .isEqualByComparingTo("6.7230");
        }

        @Test
        void custoPorPorcao() {
            assertThat(calculo.custoPorPorcao(bd("100.00"), 8)).isEqualByComparingTo("12.50");
            assertThat(calculo.custoPorPorcao(bd("10.00"), 3)).isEqualByComparingTo("3.3333");
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void porcoesInvalidasSaoRejeitadas(int porcoes) {
            assertThatThrownBy(() -> calculo.custoPorPorcao(bd("10"), porcoes))
                    .isInstanceOf(RegraNegocioException.class);
        }
    }

    @Nested
    @DisplayName("Margem, preço sugerido e lucro")
    class PrecoELucro {

        @Test
        @DisplayName("exemplo do enunciado: custo R$ 100,00 e margem 30% -> preço R$ 142,86 e lucro R$ 42,86")
        void exemploDoEnunciado() {
            BigDecimal preco = calculo.precoVendaSugerido(bd("100.00"), bd("30"));
            BigDecimal lucro = calculo.lucroEstimado(preco, bd("100.00"));

            assertThat(duasCasas(preco)).isEqualByComparingTo("142.86");
            assertThat(duasCasas(lucro)).isEqualByComparingTo("42.86");
        }

        @Test
        @DisplayName("a margem é sobre o preço de venda, não um acréscimo sobre o custo")
        void margemSobreOPrecoDeVenda() {
            BigDecimal preco = calculo.precoVendaSugerido(bd("100.00"), bd("30"));
            BigDecimal lucro = calculo.lucroEstimado(preco, bd("100.00"));

            // lucro / preço = 30% (e não 30% do custo, que daria R$ 130,00)
            assertThat(lucro.divide(preco, 4, RoundingMode.HALF_UP)).isEqualByComparingTo("0.30");
            assertThat(duasCasas(preco)).isNotEqualByComparingTo("130.00");
        }

        @ParameterizedTest(name = "custo {0} com margem {1}% -> preço {2}")
        @CsvSource({
                "100.00, 0,     100.00",
                "100.00, 50,    200.00",
                "15.313, 40,    25.52",
                "10.00,  99.99, 100000.00",
                "0.50,   25,    0.67"
        })
        void precoSugerido(String custo, String margem, String precoEsperado) {
            assertThat(duasCasas(calculo.precoVendaSugerido(bd(custo), bd(margem)))).isEqualByComparingTo(precoEsperado);
        }

        @Test
        void margemZeroNaoGeraLucro() {
            BigDecimal preco = calculo.precoVendaSugerido(bd("50.00"), BigDecimal.ZERO);
            assertThat(calculo.lucroEstimado(preco, bd("50.00"))).isEqualByComparingTo("0");
        }

        @ParameterizedTest(name = "margem {0}% é rejeitada")
        @ValueSource(strings = {"-0.01", "-10", "100", "100.00", "150"})
        void margensInvalidasSaoRejeitadas(String margem) {
            assertThatThrownBy(() -> calculo.validarMargem(bd(margem))).isInstanceOf(RegraNegocioException.class);
            assertThatThrownBy(() -> calculo.precoVendaSugerido(bd("10"), bd(margem)))
                    .isInstanceOf(RegraNegocioException.class);
        }

        @ParameterizedTest(name = "margem {0}% é aceita")
        @ValueSource(strings = {"0", "0.01", "30", "99.99"})
        void margensValidasSaoAceitas(String margem) {
            assertThatCode(() -> calculo.validarMargem(bd(margem))).doesNotThrowAnyException();
        }

        @Test
        void margemNulaERejeitada() {
            assertThatThrownBy(() -> calculo.validarMargem(null)).isInstanceOf(RegraNegocioException.class);
        }
    }

    @Nested
    @DisplayName("Cálculo completo da receita")
    class CalculoCompleto {

        @Test
        @DisplayName("bolo simples com unidades diferentes das de compra")
        void boloSimples() {
            Ingrediente farinha = new Ingrediente("Farinha de trigo", KG, bd("5.50"), bd("1"), true);
            Ingrediente acucar = new Ingrediente("Açúcar", KG, bd("4.80"), bd("1"), true);
            Ingrediente ovos = new Ingrediente("Ovos", UN, bd("13.90"), bd("12"), true);
            Ingrediente leite = new Ingrediente("Leite", L, bd("5.20"), bd("1"), true);
            Ingrediente manteiga = new Ingrediente("Manteiga", G, bd("11.90"), bd("200"), true);
            Ingrediente fermento = new Ingrediente("Fermento", G, bd("4.50"), bd("100"), true);

            ResultadoFinanceiro resultado = calculo.calcular(List.of(
                    new ItemCalculo(farinha, bd("500"), G),     // 2,75
                    new ItemCalculo(acucar, bd("300"), G),      // 1,44
                    new ItemCalculo(ovos, bd("3"), UN),         // 3,475
                    new ItemCalculo(leite, bd("240"), ML),      // 1,248
                    new ItemCalculo(manteiga, bd("100"), G),    // 5,95
                    new ItemCalculo(fermento, bd("10"), G)      // 0,45
            ), 12, bd("40"));

            assertThat(resultado.custosItens()).hasSize(6);
            assertThat(resultado.custosItens().get(0)).isEqualByComparingTo("2.75");
            assertThat(resultado.custoTotal()).isEqualByComparingTo("15.3130");
            assertThat(resultado.custoPorPorcao()).isEqualByComparingTo("1.2761");
            assertThat(resultado.precoVendaSugerido()).isEqualByComparingTo("25.5217");
            assertThat(resultado.lucroEstimado()).isEqualByComparingTo("10.2087");

            assertThat(duasCasas(resultado.custoTotal())).isEqualByComparingTo("15.31");
            assertThat(duasCasas(resultado.custoPorPorcao())).isEqualByComparingTo("1.28");
            assertThat(duasCasas(resultado.precoVendaSugerido())).isEqualByComparingTo("25.52");
            assertThat(duasCasas(resultado.lucroEstimado())).isEqualByComparingTo("10.21");
        }

        @Test
        void receitaSemIngredientesERejeitada() {
            assertThatThrownBy(() -> calculo.calcular(List.of(), 4, bd("30")))
                    .isInstanceOf(RegraNegocioException.class);
        }

        @Test
        void margemInvalidaERejeitadaAntesDeCalcular() {
            Ingrediente farinha = new Ingrediente("Farinha", KG, bd("5.50"), bd("1"), true);
            assertThatThrownBy(() -> calculo.calcular(List.of(new ItemCalculo(farinha, bd("1"), KG)), 4, bd("100")))
                    .isInstanceOf(RegraNegocioException.class);
        }
    }
}
