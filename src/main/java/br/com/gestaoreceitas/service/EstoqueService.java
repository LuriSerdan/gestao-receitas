package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.EntradaEstoqueRequest;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MovimentacaoEstoque;
import br.com.gestaoreceitas.model.Producao;
import br.com.gestaoreceitas.model.TipoMovimentacao;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MovimentacaoEstoqueRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Estoque dos ingredientes.
 *
 * Toda mudança no estoque gera uma movimentação (entrada, saída por produção ou
 * ajuste), guardando a quantidade e o estoque resultante. O estoque fica na unidade
 * de compra do ingrediente; entradas em outra unidade compatível são convertidas
 * (ex.: entrada de 500 g em farinha comprada em KG -> 0,5 kg).
 *
 * Estoque vazio (null) significa que o ingrediente ainda não tem estoque controlado.
 */
@Service
public class EstoqueService {

    private static final int LIMITE_MOVIMENTACOES = 50;

    /** Casas decimais do estoque (iguais às colunas do banco). */
    private static final int ESCALA_ESTOQUE = 3;

    private final IngredienteRepository ingredienteRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final CalculoCustoService calculoCustoService;

    public EstoqueService(IngredienteRepository ingredienteRepository,
                          MovimentacaoEstoqueRepository movimentacaoRepository,
                          CalculoCustoService calculoCustoService) {
        this.ingredienteRepository = ingredienteRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.calculoCustoService = calculoCustoService;
    }

    /** Registra uma entrada (compra) e soma ao estoque atual. */
    @Transactional
    public MovimentacaoEstoque registrarEntrada(Long ingredienteId, EntradaEstoqueRequest dados) {
        Ingrediente ingrediente = ingredienteRepository.findById(ingredienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ingrediente não encontrado."));
        if (!dados.unidadeMedida().isCompativelCom(ingrediente.getUnidadeMedida())) {
            throw new RegraNegocioException("A unidade '" + dados.unidadeMedida().getSigla()
                    + "' não é compatível com '" + ingrediente.getNome() + "', comprado em "
                    + ingrediente.getUnidadeMedida().getSigla() + ".");
        }
        BigDecimal quantidade = calculoCustoService.converter(dados.quantidade(), dados.unidadeMedida(),
                ingrediente.getUnidadeMedida()).setScale(ESCALA_ESTOQUE, RoundingMode.HALF_UP);
        if (quantidade.signum() <= 0) {
            throw new RegraNegocioException("A quantidade é pequena demais para a unidade de compra.");
        }
        return movimentar(ingrediente, TipoMovimentacao.ENTRADA, quantidade, Textos.opcional(dados.observacao()),
                null);
    }

    /**
     * Define o estoque informado no cadastro do ingrediente. Se mudar, registra um ajuste
     * com a diferença. Estoque vazio (null) apenas deixa de controlar o estoque.
     */
    @Transactional
    public void definirEstoque(Ingrediente ingrediente, BigDecimal novoEstoque, String observacao) {
        BigDecimal atual = ingrediente.getEstoqueAtual();
        if (novoEstoque == null) {
            ingrediente.setEstoqueAtual(null);
            return;
        }
        BigDecimal diferenca = novoEstoque.subtract(atual == null ? BigDecimal.ZERO : atual);
        if (atual != null && diferenca.signum() == 0) {
            return;
        }
        movimentar(ingrediente, TipoMovimentacao.AJUSTE, diferenca, observacao, null);
    }

    /**
     * Baixa do estoque o que uma produção consumiu. A quantidade deve estar na unidade
     * de compra e a disponibilidade já deve ter sido conferida.
     */
    @Transactional
    public MovimentacaoEstoque baixarPorProducao(Ingrediente ingrediente, BigDecimal quantidade, Producao producao) {
        return movimentar(ingrediente, TipoMovimentacao.SAIDA_PRODUCAO, quantidade.negate(),
                "Produção de " + producao.getReceita().getNome(), producao);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoque> movimentacoesDoIngrediente(Long ingredienteId) {
        return movimentacaoRepository.doIngrediente(ingredienteId, PageRequest.of(0, LIMITE_MOVIMENTACOES));
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoque> movimentacoesRecentes() {
        return movimentacaoRepository.recentes(PageRequest.of(0, LIMITE_MOVIMENTACOES));
    }

    /** Ingredientes ativos com estoque igual ou abaixo do mínimo (ou sem estoque, se houver mínimo). */
    @Transactional(readOnly = true)
    public List<Ingrediente> estoqueBaixo() {
        return ingredienteRepository.findComEstoqueBaixo();
    }

    @Transactional
    public void excluirDoIngrediente(Long ingredienteId) {
        movimentacaoRepository.excluirDoIngrediente(ingredienteId);
    }

    private MovimentacaoEstoque movimentar(Ingrediente ingrediente, TipoMovimentacao tipo, BigDecimal quantidade,
                                           String observacao, Producao producao) {
        BigDecimal atual = ingrediente.getEstoqueAtual() == null ? BigDecimal.ZERO : ingrediente.getEstoqueAtual();
        BigDecimal resultante = atual.add(quantidade);
        if (resultante.signum() < 0) {
            throw new RegraNegocioException("O estoque de '" + ingrediente.getNome() + "' ficaria negativo.");
        }
        ingrediente.setEstoqueAtual(resultante);
        return movimentacaoRepository.save(new MovimentacaoEstoque(ingrediente, tipo, quantidade, resultante,
                observacao, producao));
    }
}
