package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.NecessidadeResponse;
import br.com.gestaoreceitas.dto.ProducaoRequest;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.Producao;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.repository.ProducaoRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Produção de receitas com baixa automática do estoque.
 *
 * Cada lote é a receita inteira (não há ajuste de porções). Para cada ingrediente,
 * a quantidade usada na receita (já convertida da medida caseira, se houver) é
 * multiplicada pelos lotes e convertida para a unidade de compra antes da baixa.
 * A produção só é registrada se houver estoque suficiente de todos os ingredientes.
 */
@Service
public class ProducaoService {

    /** Fuso usado para "hoje" (o servidor pode estar em outro fuso). */
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private static final int ESCALA_ESTOQUE = 3;

    private final ProducaoRepository producaoRepository;
    private final ReceitaRepository receitaRepository;
    private final EstoqueService estoqueService;
    private final CalculoCustoService calculoCustoService;

    public ProducaoService(ProducaoRepository producaoRepository, ReceitaRepository receitaRepository,
                           EstoqueService estoqueService, CalculoCustoService calculoCustoService) {
        this.producaoRepository = producaoRepository;
        this.receitaRepository = receitaRepository;
        this.estoqueService = estoqueService;
        this.calculoCustoService = calculoCustoService;
    }

    public static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }

    @Transactional(readOnly = true)
    public List<Producao> listar() {
        return producaoRepository.listarComReceita();
    }

    /** O que a produção consumiria de cada ingrediente e se há estoque. Nada é salvo. */
    @Transactional(readOnly = true)
    public List<NecessidadeResponse> necessidades(Long receitaId, int lotes) {
        validarLotes(lotes);
        return calcularNecessidades(buscarReceita(receitaId), lotes);
    }

    @Transactional
    public Producao registrar(ProducaoRequest dados) {
        validarLotes(dados.lotes());
        LocalDate data = dados.dataProducao() != null ? dados.dataProducao() : hoje();
        if (data.isAfter(hoje())) {
            throw new RegraNegocioException("A data da produção não pode estar no futuro.");
        }
        Receita receita = buscarReceita(dados.receitaId());
        List<NecessidadeResponse> necessidades = calcularNecessidades(receita, dados.lotes());

        List<String> faltas = necessidades.stream()
                .filter(n -> !n.suficiente())
                .map(n -> n.ingredienteNome() + " (precisa de " + numero(n.necessario()) + " " + n.unidadeSigla()
                        + ", há " + numero(n.disponivel()) + " " + n.unidadeSigla() + ")")
                .toList();
        if (!faltas.isEmpty()) {
            throw new RegraNegocioException("Estoque insuficiente: " + String.join("; ", faltas)
                    + ". Registre as entradas antes da produção.");
        }

        Producao producao = producaoRepository.save(new Producao(receita, dados.lotes(), data,
                Textos.opcional(dados.observacao())));
        List<ReceitaIngrediente> itens = receita.getItens();
        for (int i = 0; i < itens.size(); i++) {
            estoqueService.baixarPorProducao(itens.get(i).getIngrediente(), necessidades.get(i).necessario(),
                    producao);
        }
        return producao;
    }

    private List<NecessidadeResponse> calcularNecessidades(Receita receita, int lotes) {
        List<NecessidadeResponse> resultado = new ArrayList<>();
        for (ReceitaIngrediente item : receita.getItens()) {
            Ingrediente ingrediente = item.getIngrediente();
            BigDecimal usado = item.getQuantidadeEquivalente().multiply(BigDecimal.valueOf(lotes));
            BigDecimal necessario = calculoCustoService.converter(usado, item.getUnidadeMedida(),
                    ingrediente.getUnidadeMedida()).setScale(ESCALA_ESTOQUE, RoundingMode.HALF_UP);
            BigDecimal disponivel = ingrediente.getEstoqueAtual() == null
                    ? BigDecimal.ZERO : ingrediente.getEstoqueAtual();
            resultado.add(new NecessidadeResponse(ingrediente.getId(), ingrediente.getNome(), necessario,
                    disponivel, ingrediente.getUnidadeMedida().getSigla(), disponivel.compareTo(necessario) >= 0));
        }
        return resultado;
    }

    private Receita buscarReceita(Long receitaId) {
        if (receitaId == null) {
            throw new RegraNegocioException("Selecione a receita.");
        }
        return receitaRepository.findComItensById(receitaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Receita não encontrada."));
    }

    private static void validarLotes(Integer lotes) {
        if (lotes == null || lotes < 1 || lotes > 1000) {
            throw new RegraNegocioException("Informe de 1 a 1000 lotes.");
        }
    }

    private static String numero(BigDecimal valor) {
        return new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")))
                .format(valor);
    }
}
