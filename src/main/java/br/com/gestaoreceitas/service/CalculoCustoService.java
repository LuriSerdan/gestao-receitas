package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Cálculos financeiros das receitas. Não acessa o banco: recebe os dados e devolve os valores.
 *
 * Precisão:
 * - todos os cálculos usam BigDecimal;
 * - os resultados são mantidos com 4 casas decimais (ESCALA) e arredondamento HALF_UP;
 * - o arredondamento para 2 casas acontece apenas na apresentação (DTOs de resposta).
 *
 * Fórmulas:
 * - custo do item       = preço de compra x (quantidade usada convertida para a unidade de compra) / quantidade de compra
 * - custo total         = soma dos custos dos itens
 * - custo por porção    = custo total / porções
 * - preço sugerido      = custo total / (1 - margem / 100)   (calculado como custo x 100 / (100 - margem))
 * - lucro estimado      = preço sugerido - custo total
 *
 * A margem é o percentual do lucro SOBRE O PREÇO DE VENDA (0 <= margem < 100).
 */
@Service
public class CalculoCustoService {

    /** Casas decimais dos valores calculados (iguais às colunas do banco). */
    public static final int ESCALA = 4;

    /** Casas usadas em divisões intermediárias, antes do arredondamento final. */
    private static final int ESCALA_INTERMEDIARIA = 10;

    private static final RoundingMode ARREDONDAMENTO = RoundingMode.HALF_UP;
    private static final BigDecimal CEM = new BigDecimal("100");

    /** Um item a calcular: ingrediente (com preço e unidade de compra), quantidade e unidade usadas. */
    public record ItemCalculo(Ingrediente ingrediente, BigDecimal quantidade, UnidadeMedida unidade) {
    }

    /** Resultado completo do cálculo de uma receita. */
    public record ResultadoFinanceiro(List<BigDecimal> custosItens, BigDecimal custoTotal, BigDecimal custoPorPorcao,
                                      BigDecimal margemLucro, BigDecimal precoVendaSugerido,
                                      BigDecimal lucroEstimado) {
    }

    /**
     * Converte uma quantidade entre unidades da mesma grandeza (ex.: 250 G -> 0,25 KG).
     * Unidades de grandezas diferentes (ex.: UN -> G) não são convertidas.
     */
    public BigDecimal converter(BigDecimal quantidade, UnidadeMedida de, UnidadeMedida para) {
        exigirPositivo(quantidade, "A quantidade");
        if (de == null || para == null) {
            throw new RegraNegocioException("Informe as unidades de medida.");
        }
        if (!de.isCompativelCom(para)) {
            throw new RegraNegocioException("Não é possível converter " + de.getSigla() + " em " + para.getSigla()
                    + ": as unidades medem grandezas diferentes.");
        }
        if (de == para) {
            return quantidade;
        }
        return quantidade.multiply(de.getFatorParaBase())
                .divide(para.getFatorParaBase(), ESCALA_INTERMEDIARIA, ARREDONDAMENTO);
    }

    /**
     * Custo da quantidade usada de um ingrediente.
     * Ex.: 1 KG custa R$ 8,00 e a receita usa 250 G -> R$ 2,0000.
     */
    public BigDecimal custoItem(BigDecimal precoCompra, BigDecimal quantidadeCompra, UnidadeMedida unidadeCompra,
                                BigDecimal quantidadeUsada, UnidadeMedida unidadeUsada) {
        exigirPositivo(precoCompra, "O preço de compra");
        exigirPositivo(quantidadeCompra, "A quantidade de compra");
        BigDecimal usadaNaUnidadeDeCompra = converter(quantidadeUsada, unidadeUsada, unidadeCompra);
        return precoCompra.multiply(usadaNaUnidadeDeCompra).divide(quantidadeCompra, ESCALA, ARREDONDAMENTO);
    }

    public BigDecimal custoItem(Ingrediente ingrediente, BigDecimal quantidadeUsada, UnidadeMedida unidadeUsada) {
        return custoItem(ingrediente.getPrecoCompra(), ingrediente.getQuantidadeCompra(),
                ingrediente.getUnidadeMedida(), quantidadeUsada, unidadeUsada);
    }

    public BigDecimal custoTotal(List<BigDecimal> custosItens) {
        return custosItens.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(ESCALA, ARREDONDAMENTO);
    }

    public BigDecimal custoPorPorcao(BigDecimal custoTotal, Integer porcoes) {
        if (porcoes == null || porcoes <= 0) {
            throw new RegraNegocioException("A quantidade de porções deve ser maior que zero.");
        }
        return custoTotal.divide(BigDecimal.valueOf(porcoes), ESCALA, ARREDONDAMENTO);
    }

    /** A margem deve ser maior ou igual a 0 e menor que 100. */
    public void validarMargem(BigDecimal margem) {
        if (margem == null) {
            throw new RegraNegocioException("Informe a margem de lucro.");
        }
        if (margem.signum() < 0) {
            throw new RegraNegocioException("A margem de lucro não pode ser negativa.");
        }
        if (margem.compareTo(CEM) >= 0) {
            throw new RegraNegocioException("A margem de lucro deve ser menor que 100%.");
        }
    }

    /** Preço de venda = custo total / (1 - margem / 100). Ex.: R$ 100,00 com 30% -> R$ 142,8571. */
    public BigDecimal precoVendaSugerido(BigDecimal custoTotal, BigDecimal margem) {
        validarMargem(margem);
        // custo / (1 - m/100) == custo * 100 / (100 - m): mesma fórmula, sem dízimas intermediárias
        return custoTotal.multiply(CEM).divide(CEM.subtract(margem), ESCALA, ARREDONDAMENTO);
    }

    public BigDecimal lucroEstimado(BigDecimal precoVenda, BigDecimal custoTotal) {
        return precoVenda.subtract(custoTotal).setScale(ESCALA, ARREDONDAMENTO);
    }

    /** Calcula todos os valores de uma receita de uma vez. */
    public ResultadoFinanceiro calcular(List<ItemCalculo> itens, Integer porcoes, BigDecimal margem) {
        validarMargem(margem);
        if (itens == null || itens.isEmpty()) {
            throw new RegraNegocioException("A receita deve ter pelo menos um ingrediente.");
        }
        List<BigDecimal> custos = itens.stream()
                .map(item -> custoItem(item.ingrediente(), item.quantidade(), item.unidade()))
                .toList();
        BigDecimal total = custoTotal(custos);
        BigDecimal porPorcao = custoPorPorcao(total, porcoes);
        BigDecimal preco = precoVendaSugerido(total, margem);
        BigDecimal lucro = lucroEstimado(preco, total);
        return new ResultadoFinanceiro(custos, total, porPorcao, margem, preco, lucro);
    }

    private static void exigirPositivo(BigDecimal valor, String descricao) {
        if (valor == null || valor.signum() <= 0) {
            throw new RegraNegocioException(descricao + " deve ser maior que zero.");
        }
    }
}
