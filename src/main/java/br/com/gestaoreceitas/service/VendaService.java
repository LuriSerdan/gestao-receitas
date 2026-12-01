package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.ResumoVendasResponse;
import br.com.gestaoreceitas.dto.VendaRequest;
import br.com.gestaoreceitas.dto.VendaResponse;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.Venda;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import br.com.gestaoreceitas.repository.VendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Vendas e faturamento real.
 *
 * Diferente dos relatórios (estimativas a partir do preço sugerido), aqui os
 * valores são os efetivamente vendidos: preço cobrado x porções, com o custo
 * por porção da receita no dia da venda.
 */
@Service
public class VendaService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final VendaRepository vendaRepository;
    private final ReceitaRepository receitaRepository;

    public VendaService(VendaRepository vendaRepository, ReceitaRepository receitaRepository) {
        this.vendaRepository = vendaRepository;
        this.receitaRepository = receitaRepository;
    }

    /** Preço sugerido por porção: preço de venda sugerido da receita / porções, com 2 casas. */
    public static BigDecimal precoSugeridoPorPorcao(Receita receita) {
        return receita.getPrecoVendaSugerido().divide(BigDecimal.valueOf(receita.getPorcoes()), 2,
                RoundingMode.HALF_UP);
    }

    @Transactional
    public Venda registrar(VendaRequest dados) {
        if (dados.quantidadePorcoes() == null || dados.quantidadePorcoes() < 1) {
            throw new RegraNegocioException("Informe pelo menos 1 porção.");
        }
        LocalDate data = dados.dataVenda() != null ? dados.dataVenda() : Datas.hoje();
        if (data.isAfter(Datas.hoje())) {
            throw new RegraNegocioException("A data da venda não pode estar no futuro.");
        }
        if (dados.receitaId() == null) {
            throw new RegraNegocioException("Selecione a receita vendida.");
        }
        Receita receita = receitaRepository.findById(dados.receitaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Receita não encontrada."));
        BigDecimal preco = dados.precoUnitario() != null ? dados.precoUnitario() : precoSugeridoPorPorcao(receita);
        if (preco.signum() <= 0) {
            throw new RegraNegocioException("O preço por porção deve ser maior que zero.");
        }
        return vendaRepository.save(new Venda(receita, data, dados.quantidadePorcoes(), preco,
                Textos.opcional(dados.observacao())));
    }

    @Transactional
    public void excluir(Long id) {
        Venda venda = vendaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Venda não encontrada."));
        vendaRepository.delete(venda);
    }

    @Transactional(readOnly = true)
    public List<Venda> listar(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        return vendaRepository.buscarPorPeriodo(inicio, fim);
    }

    /** Totais, série por dia e ranking por receita do período [inicio, fim] (nulos = sem limite). */
    @Transactional(readOnly = true)
    public ResumoVendasResponse resumo(LocalDate inicio, LocalDate fim) {
        List<Venda> vendas = listar(inicio, fim);

        BigDecimal faturamento = BigDecimal.ZERO;
        BigDecimal custo = BigDecimal.ZERO;
        long porcoes = 0;
        Map<LocalDate, BigDecimal[]> porDia = new TreeMap<>();
        Map<Long, Acumulado> porReceita = new LinkedHashMap<>();
        for (Venda v : vendas) {
            faturamento = faturamento.add(v.getValorTotal());
            custo = custo.add(v.getCustoTotal());
            porcoes += v.getQuantidadePorcoes();

            BigDecimal[] dia = porDia.computeIfAbsent(v.getDataVenda(),
                    d -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            dia[0] = dia[0].add(v.getValorTotal());
            dia[1] = dia[1].add(v.getLucro());

            Acumulado receita = porReceita.computeIfAbsent(v.getReceita().getId(),
                    id -> new Acumulado(id, v.getReceita().getNome()));
            receita.porcoes += v.getQuantidadePorcoes();
            receita.faturamento = receita.faturamento.add(v.getValorTotal());
            receita.lucro = receita.lucro.add(v.getLucro());
        }
        BigDecimal lucro = faturamento.subtract(custo);
        BigDecimal margem = faturamento.signum() > 0
                ? lucro.multiply(CEM).divide(faturamento, 2, RoundingMode.HALF_UP) : null;

        List<ResumoVendasResponse.Dia> dias = new ArrayList<>();
        porDia.forEach((data, valores) -> dias.add(new ResumoVendasResponse.Dia(data,
                duasCasas(valores[0]), duasCasas(valores[1]))));
        List<ResumoVendasResponse.PorReceita> receitas = porReceita.values().stream()
                .sorted(Comparator.comparing((Acumulado a) -> a.faturamento).reversed()
                        .thenComparing(a -> a.nome, String.CASE_INSENSITIVE_ORDER))
                .map(a -> new ResumoVendasResponse.PorReceita(a.id, a.nome, a.porcoes, duasCasas(a.faturamento),
                        duasCasas(a.lucro)))
                .toList();

        return new ResumoVendasResponse(inicio, fim, vendas.size(), porcoes, duasCasas(faturamento),
                duasCasas(custo), duasCasas(lucro), margem, dias, receitas,
                vendas.stream().map(VendaResponse::de).toList());
    }

    private static void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data inicial deve ser anterior ou igual à data final.");
        }
    }

    private static BigDecimal duasCasas(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private static final class Acumulado {
        private final Long id;
        private final String nome;
        private long porcoes;
        private BigDecimal faturamento = BigDecimal.ZERO;
        private BigDecimal lucro = BigDecimal.ZERO;

        private Acumulado(Long id, String nome) {
            this.id = id;
            this.nome = nome;
        }
    }
}
