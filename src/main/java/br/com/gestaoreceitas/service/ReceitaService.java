package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.ItemReceitaRequest;
import br.com.gestaoreceitas.dto.ReceitaRequest;
import br.com.gestaoreceitas.dto.ResumoFinanceiroResponse;
import br.com.gestaoreceitas.dto.SimulacaoRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.Receita;
import br.com.gestaoreceitas.model.ReceitaIngrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MedidaCaseiraRepository;
import br.com.gestaoreceitas.repository.ProducaoRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import br.com.gestaoreceitas.repository.VendaRepository;
import br.com.gestaoreceitas.service.CalculoCustoService.ItemCalculo;
import br.com.gestaoreceitas.service.CalculoCustoService.ResultadoFinanceiro;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Regras de negócio de receitas.
 *
 * Sempre que uma receita é criada ou editada, os custos são recalculados a partir
 * dos preços atuais dos ingredientes. Quando o preço de um ingrediente muda,
 * recalcularPorIngrediente atualiza todas as receitas que o usam.
 *
 * A quantidade de porções é fixa: não há ajuste de porções nem quantidades ajustadas.
 *
 * Itens medidos em medida caseira (ex.: 2 xícaras de farinha) são convertidos pela
 * equivalência cadastrada (1 xícara = 120 g -> 240 g) antes do cálculo do custo.
 */
@Service
public class ReceitaService {

    private final ReceitaRepository receitaRepository;
    private final CategoriaRepository categoriaRepository;
    private final IngredienteRepository ingredienteRepository;
    private final CalculoCustoService calculoCustoService;
    private final MedidaCaseiraRepository medidaCaseiraRepository;
    private final ProducaoRepository producaoRepository;
    private final VendaRepository vendaRepository;

    public ReceitaService(ReceitaRepository receitaRepository, CategoriaRepository categoriaRepository,
                          IngredienteRepository ingredienteRepository, CalculoCustoService calculoCustoService,
                          MedidaCaseiraRepository medidaCaseiraRepository, ProducaoRepository producaoRepository,
                          VendaRepository vendaRepository) {
        this.receitaRepository = receitaRepository;
        this.categoriaRepository = categoriaRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.calculoCustoService = calculoCustoService;
        this.medidaCaseiraRepository = medidaCaseiraRepository;
        this.producaoRepository = producaoRepository;
        this.vendaRepository = vendaRepository;
    }

    /** Item da requisição já validado, com o ingrediente e a medida caseira (se houver) carregados. */
    private record ItemResolvido(ItemReceitaRequest dados, Ingrediente ingrediente, MedidaCaseira medida) {

        UnidadeMedida unidade() {
            return medida != null ? medida.getUnidadeMedida() : dados.unidadeMedida();
        }

        ReceitaIngrediente novoItem() {
            return medida != null
                    ? new ReceitaIngrediente(ingrediente, dados.quantidade(), medida)
                    : new ReceitaIngrediente(ingrediente, dados.quantidade(), dados.unidadeMedida());
        }

        ItemCalculo paraCalculo() {
            BigDecimal quantidade = medida != null ? medida.equivalente(dados.quantidade()) : dados.quantidade();
            return new ItemCalculo(ingrediente, quantidade, unidade());
        }
    }

    /** Lista receitas filtrando opcionalmente por nome e categoria. */
    @Transactional(readOnly = true)
    public List<Receita> listar(String nome, Long categoriaId) {
        return receitaRepository.buscar(Textos.opcional(nome), categoriaId);
    }

    /** Receita com ingredientes carregados. */
    @Transactional(readOnly = true)
    public Receita buscarPorId(Long id) {
        return receitaRepository.findComItensById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Receita não encontrada."));
    }

    @Transactional
    public Receita criar(ReceitaRequest dados) {
        calculoCustoService.validarMargem(dados.margemLucro());
        Categoria categoria = buscarCategoria(dados.categoriaId());
        List<ItemResolvido> itens = resolverItens(dados.ingredientes(), Set.of(), false);

        Receita receita = new Receita(Textos.normalizarNome(dados.nome()), categoria, dados.porcoes(),
                dados.margemLucro());
        preencherTextos(receita, dados);
        itens.forEach(item -> receita.adicionarItem(item.novoItem()));

        aplicarCalculo(receita);
        return receitaRepository.save(receita);
    }

    /**
     * Edita a receita. Os itens são sincronizados com a lista enviada:
     * ingredientes que continuam têm a quantidade atualizada, os novos são
     * adicionados e os que saíram da lista são removidos.
     */
    @Transactional
    public Receita atualizar(Long id, ReceitaRequest dados) {
        calculoCustoService.validarMargem(dados.margemLucro());
        Receita receita = buscarPorId(id);
        Categoria categoria = buscarCategoria(dados.categoriaId());

        Map<Long, ReceitaIngrediente> itensAtuais = receita.getItens().stream()
                .collect(Collectors.toMap(item -> item.getIngrediente().getId(), Function.identity()));
        List<ItemResolvido> itens = resolverItens(dados.ingredientes(), itensAtuais.keySet(), false);

        receita.setNome(Textos.normalizarNome(dados.nome()));
        receita.setCategoria(categoria);
        receita.setPorcoes(dados.porcoes());
        receita.setMargemLucro(dados.margemLucro());
        preencherTextos(receita, dados);

        Set<Long> idsEnviados = new HashSet<>();
        for (ItemResolvido item : itens) {
            idsEnviados.add(item.ingrediente().getId());
            ReceitaIngrediente existente = itensAtuais.get(item.ingrediente().getId());
            if (existente != null) {
                existente.setQuantidade(item.dados().quantidade());
                existente.usar(item.medida(), item.dados().unidadeMedida());
            } else {
                receita.adicionarItem(item.novoItem());
            }
        }
        itensAtuais.forEach((ingredienteId, item) -> {
            if (!idsEnviados.contains(ingredienteId)) {
                receita.removerItem(item);
            }
        });

        aplicarCalculo(receita);
        return receita;
    }

    /** Exclui a receita. Receitas com produções ou vendas registradas não podem ser excluídas (histórico). */
    @Transactional
    public void excluir(Long id) {
        Receita receita = receitaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Receita não encontrada."));
        long producoes = producaoRepository.countByReceitaId(id);
        if (producoes > 0) {
            throw new ConflitoException("A receita tem " + producoes + " produção(ões) registrada(s) e não pode "
                    + "ser excluída, para não perder o histórico.");
        }
        long vendas = vendaRepository.countByReceitaId(id);
        if (vendas > 0) {
            throw new ConflitoException("A receita tem " + vendas + " venda(s) registrada(s) e não pode ser "
                    + "excluída, para não perder o histórico de faturamento.");
        }
        receitaRepository.delete(receita);
    }

    /** Calcula o resumo financeiro sem salvar nada (pré-visualização na tela). */
    @Transactional(readOnly = true)
    public ResumoFinanceiroResponse simular(SimulacaoRequest dados) {
        calculoCustoService.validarMargem(dados.margemLucro());
        // Na simulação são aceitos ingredientes desativados, pois a tela pode estar editando
        // uma receita antiga que ainda os usa; o salvamento faz a validação definitiva.
        List<ItemResolvido> resolvidos = resolverItens(dados.ingredientes(), Set.of(), true);

        List<ItemCalculo> itens = resolvidos.stream().map(ItemResolvido::paraCalculo).toList();
        ResultadoFinanceiro resultado = calculoCustoService.calcular(itens, dados.porcoes(), dados.margemLucro());

        List<ResumoFinanceiroResponse.Item> itensResposta = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            ItemCalculo item = itens.get(i);
            itensResposta.add(new ResumoFinanceiroResponse.Item(item.ingrediente().getId(),
                    item.ingrediente().getNome(), item.quantidade(), item.unidade(), resultado.custosItens().get(i)));
        }
        return ResumoFinanceiroResponse.de(resultado.custoTotal(), resultado.custoPorPorcao(),
                resultado.margemLucro(), resultado.precoVendaSugerido(), resultado.lucroEstimado(), itensResposta);
    }

    /**
     * Recalcula as receitas que usam o ingrediente (chamado quando o preço,
     * a quantidade de compra ou a unidade do ingrediente mudam).
     *
     * @return quantidade de receitas recalculadas
     */
    @Transactional
    public int recalcularPorIngrediente(Long ingredienteId) {
        List<Receita> receitas = receitaRepository.findByIngredienteId(ingredienteId);
        receitas.forEach(this::aplicarCalculo);
        return receitas.size();
    }

    /** Calcula e grava na receita e em cada item os valores financeiros. */
    void aplicarCalculo(Receita receita) {
        List<ReceitaIngrediente> itens = receita.getItens();
        List<ItemCalculo> paraCalcular = itens.stream()
                .map(item -> new ItemCalculo(item.getIngrediente(), item.getQuantidadeEquivalente(),
                        item.getUnidadeMedida()))
                .toList();

        ResultadoFinanceiro resultado = calculoCustoService.calcular(
                paraCalcular, receita.getPorcoes(), receita.getMargemLucro());

        for (int i = 0; i < itens.size(); i++) {
            itens.get(i).setCusto(resultado.custosItens().get(i));
        }
        receita.setCustoTotal(resultado.custoTotal());
        receita.setCustoPorPorcao(resultado.custoPorPorcao());
        receita.setPrecoVendaSugerido(resultado.precoVendaSugerido());
        receita.setLucroEstimado(resultado.lucroEstimado());
    }

    private Categoria buscarCategoria(Long categoriaId) {
        return categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new RegraNegocioException("A categoria informada não existe."));
    }

    /**
     * Carrega e valida os ingredientes da requisição:
     * - não pode haver ingrediente repetido;
     * - todos precisam existir;
     * - a unidade usada precisa ser compatível com a unidade de compra;
     * - a medida caseira, quando informada, precisa ser do próprio ingrediente;
     * - ingredientes desativados só são aceitos se já estavam na receita
     *   (ou na simulação, quando permitirInativos = true).
     *
     * @return os itens na mesma ordem da requisição
     */
    private List<ItemResolvido> resolverItens(List<ItemReceitaRequest> itens, Set<Long> idsJaNaReceita,
                                              boolean permitirInativos) {
        if (itens == null || itens.isEmpty()) {
            throw new RegraNegocioException("A receita deve ter pelo menos um ingrediente.");
        }

        Map<Long, ItemReceitaRequest> porId = new LinkedHashMap<>();
        for (ItemReceitaRequest item : itens) {
            if (porId.put(item.ingredienteId(), item) != null) {
                throw new RegraNegocioException("Um mesmo ingrediente foi informado mais de uma vez. "
                        + "Some as quantidades em um único item.");
            }
        }

        Map<Long, Ingrediente> encontrados = new HashMap<>();
        ingredienteRepository.findAllById(porId.keySet()).forEach(i -> encontrados.put(i.getId(), i));

        List<Long> inexistentes = porId.keySet().stream().filter(id -> !encontrados.containsKey(id)).toList();
        if (!inexistentes.isEmpty()) {
            throw new RegraNegocioException("Ingrediente(s) não encontrado(s): " + inexistentes + ".");
        }

        Set<Long> idsMedidas = porId.values().stream()
                .map(ItemReceitaRequest::medidaId).filter(id -> id != null).collect(Collectors.toSet());
        Map<Long, MedidaCaseira> medidas = new HashMap<>();
        if (!idsMedidas.isEmpty()) {
            medidaCaseiraRepository.findAllById(idsMedidas).forEach(m -> medidas.put(m.getId(), m));
        }

        List<ItemResolvido> resolvidos = new ArrayList<>();
        for (ItemReceitaRequest item : porId.values()) {
            Ingrediente ingrediente = encontrados.get(item.ingredienteId());
            if (!ingrediente.isAtivo() && !permitirInativos && !idsJaNaReceita.contains(ingrediente.getId())) {
                throw new RegraNegocioException("O ingrediente '" + ingrediente.getNome()
                        + "' está desativado e não pode ser adicionado.");
            }
            MedidaCaseira medida = null;
            if (item.medidaId() != null) {
                medida = medidas.get(item.medidaId());
                if (medida == null || !medida.getIngrediente().getId().equals(ingrediente.getId())) {
                    throw new RegraNegocioException("A medida caseira informada não pertence ao ingrediente '"
                            + ingrediente.getNome() + "'.");
                }
            } else if (item.unidadeMedida() == null) {
                throw new RegraNegocioException("Informe a unidade do ingrediente '" + ingrediente.getNome() + "'.");
            }
            ItemResolvido resolvido = new ItemResolvido(item, ingrediente, medida);
            if (!resolvido.unidade().isCompativelCom(ingrediente.getUnidadeMedida())) {
                throw new RegraNegocioException("A unidade '" + resolvido.unidade().getSigla()
                        + "' não é compatível com o ingrediente '" + ingrediente.getNome() + "', comprado em '"
                        + ingrediente.getUnidadeMedida().getSigla() + "'.");
            }
            resolvidos.add(resolvido);
        }
        return resolvidos;
    }

    private static void preencherTextos(Receita receita, ReceitaRequest dados) {
        receita.setDescricao(Textos.opcional(dados.descricao()));
        receita.setModoPreparo(Textos.opcional(dados.modoPreparo()));
        receita.setImagemUrl(Textos.opcional(dados.imagemUrl()));
    }
}
