package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.IngredienteRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.ReceitaIngredienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Regras de negócio de ingredientes.
 *
 * - Nome único (sem diferenciar maiúsculas).
 * - Ingrediente usado em receitas não é excluído: deve ser desativado.
 * - Se o ingrediente já é usado em receitas, a unidade só pode mudar para outra
 *   da mesma grandeza (ex.: KG -> G), para não invalidar as quantidades das receitas.
 * - Cada mudança de preço, quantidade de compra ou unidade gera um registro no
 *   histórico de preços.
 * - Ingrediente com medidas caseiras também não pode mudar de grandeza, pois as
 *   equivalências das medidas deixariam de valer.
 * - Mudanças no estoque informado no cadastro geram uma movimentação de ajuste.
 */
@Service
public class IngredienteService {

    private final IngredienteRepository ingredienteRepository;
    private final ReceitaIngredienteRepository receitaIngredienteRepository;
    private final ReceitaService receitaService;
    private final HistoricoPrecoService historicoPrecoService;
    private final MedidaCaseiraService medidaCaseiraService;
    private final EstoqueService estoqueService;

    public IngredienteService(IngredienteRepository ingredienteRepository,
                              ReceitaIngredienteRepository receitaIngredienteRepository,
                              ReceitaService receitaService,
                              HistoricoPrecoService historicoPrecoService,
                              MedidaCaseiraService medidaCaseiraService,
                              EstoqueService estoqueService) {
        this.ingredienteRepository = ingredienteRepository;
        this.receitaIngredienteRepository = receitaIngredienteRepository;
        this.receitaService = receitaService;
        this.historicoPrecoService = historicoPrecoService;
        this.medidaCaseiraService = medidaCaseiraService;
        this.estoqueService = estoqueService;
    }

    /**
     * Lista ingredientes, opcionalmente filtrando pelo nome.
     *
     * @param incluirInativos se false, retorna apenas os ativos
     */
    @Transactional(readOnly = true)
    public List<Ingrediente> listar(String nome, boolean incluirInativos) {
        String filtro = Textos.opcional(nome);
        if (filtro == null) {
            return incluirInativos
                    ? ingredienteRepository.findAllByOrderByNomeAsc()
                    : ingredienteRepository.findByAtivoTrueOrderByNomeAsc();
        }
        return incluirInativos
                ? ingredienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(filtro)
                : ingredienteRepository.findByNomeContainingIgnoreCaseAndAtivoTrueOrderByNomeAsc(filtro);
    }

    @Transactional(readOnly = true)
    public Ingrediente buscarPorId(Long id) {
        return ingredienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ingrediente não encontrado."));
    }

    /** Cadastro feito por um usuário (não é pré-cadastrado). */
    @Transactional
    public Ingrediente criar(IngredienteRequest dados) {
        String nome = Textos.normalizarNome(dados.nome());
        if (ingredienteRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoDuplicadoException("nome", "Já existe um ingrediente com este nome.");
        }
        Ingrediente ingrediente = new Ingrediente(nome, dados.unidadeMedida(), dados.precoCompra(),
                dados.quantidadeCompra(), false);
        ingrediente.setEstoqueMinimo(dados.estoqueMinimo());
        Ingrediente salvo = ingredienteRepository.save(ingrediente);
        historicoPrecoService.registrar(salvo);
        estoqueService.definirEstoque(salvo, dados.estoqueAtual(), "Estoque inicial");
        return salvo;
    }

    /**
     * Atualiza nome, unidade, preço, quantidade de compra e estoque e recalcula
     * os custos e preços sugeridos das receitas que usam o ingrediente.
     */
    @Transactional
    public Ingrediente atualizar(Long id, IngredienteRequest dados) {
        Ingrediente ingrediente = buscarPorId(id);

        String nome = Textos.normalizarNome(dados.nome());
        if (ingredienteRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoDuplicadoException("nome", "Já existe um ingrediente com este nome.");
        }

        UnidadeMedida unidadeAtual = ingrediente.getUnidadeMedida();
        UnidadeMedida novaUnidade = dados.unidadeMedida();
        if (!unidadeAtual.isCompativelCom(novaUnidade)) {
            long receitas = receitaIngredienteRepository.countByIngredienteId(id);
            if (receitas > 0) {
                throw new ConflitoException("O ingrediente é usado em " + receitas + " receita(s) medidas em "
                        + unidadeAtual.getGrandeza().name().toLowerCase() + ". A nova unidade deve ser da mesma "
                        + "grandeza (por exemplo, KG e G, ou L e ML).");
            }
            long medidas = medidaCaseiraService.contarDoIngrediente(id);
            if (medidas > 0) {
                throw new ConflitoException("O ingrediente tem " + medidas + " medida(s) caseira(s) cadastrada(s) em "
                        + unidadeAtual.getGrandeza().name().toLowerCase() + ". Exclua as medidas antes de mudar "
                        + "para uma unidade de outra grandeza.");
            }
        }

        boolean precoMudou = historicoPrecoService.precoMudou(ingrediente, dados.precoCompra(),
                dados.quantidadeCompra(), novaUnidade);

        ingrediente.setNome(nome);
        ingrediente.setUnidadeMedida(novaUnidade);
        ingrediente.setPrecoCompra(dados.precoCompra());
        ingrediente.setQuantidadeCompra(dados.quantidadeCompra());
        ingrediente.setEstoqueMinimo(dados.estoqueMinimo());
        estoqueService.definirEstoque(ingrediente, dados.estoqueAtual(), "Ajuste no cadastro do ingrediente");

        if (precoMudou) {
            historicoPrecoService.registrar(ingrediente);
        }
        receitaService.recalcularPorIngrediente(id);
        return ingrediente;
    }

    /** Desativação lógica: o ingrediente some das listas, mas as receitas antigas continuam válidas. */
    @Transactional
    public Ingrediente desativar(Long id) {
        Ingrediente ingrediente = buscarPorId(id);
        ingrediente.setAtivo(false);
        return ingrediente;
    }

    @Transactional
    public Ingrediente reativar(Long id) {
        Ingrediente ingrediente = buscarPorId(id);
        ingrediente.setAtivo(true);
        return ingrediente;
    }

    /** Quantidade de receitas que usam o ingrediente. */
    @Transactional(readOnly = true)
    public long contarReceitas(Long id) {
        return receitaIngredienteRepository.countByIngredienteId(id);
    }

    /**
     * Exclusão física, permitida somente se nenhuma receita usar o ingrediente.
     * O histórico de preços, as medidas caseiras e as movimentações de estoque do
     * ingrediente são excluídos junto.
     */
    @Transactional
    public void excluir(Long id) {
        Ingrediente ingrediente = buscarPorId(id);
        long receitas = receitaIngredienteRepository.countByIngredienteId(id);
        if (receitas > 0) {
            throw new ConflitoException("O ingrediente é usado em " + receitas + " receita(s) e não pode ser "
                    + "excluído. Desative-o para que não apareça em novas receitas.");
        }
        historicoPrecoService.excluirDoIngrediente(id);
        medidaCaseiraService.excluirDoIngrediente(id);
        estoqueService.excluirDoIngrediente(id);
        ingredienteRepository.delete(ingrediente);
    }
}
