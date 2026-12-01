package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.HistoricoPrecoResponse;
import br.com.gestaoreceitas.model.Grandeza;
import br.com.gestaoreceitas.model.HistoricoPreco;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.HistoricoPrecoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Histórico de preços dos ingredientes.
 *
 * Para comparar registros com embalagens diferentes (ex.: 1 kg por R$ 5,00 e
 * 500 g por R$ 3,00), cada registro é convertido para um preço de referência:
 * R$ por kg (massa), por L (volume) ou por unidade.
 */
@Service
public class HistoricoPrecoService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final HistoricoPrecoRepository historicoPrecoRepository;
    private final CalculoCustoService calculoCustoService;

    public HistoricoPrecoService(HistoricoPrecoRepository historicoPrecoRepository,
                                 CalculoCustoService calculoCustoService) {
        this.historicoPrecoRepository = historicoPrecoRepository;
        this.calculoCustoService = calculoCustoService;
    }

    /** Registra o preço atual do ingrediente (que já deve estar salvo). */
    @Transactional
    public HistoricoPreco registrar(Ingrediente ingrediente) {
        return historicoPrecoRepository.save(new HistoricoPreco(ingrediente));
    }

    /** Indica se a mudança de dados exige um novo registro de preço. */
    public boolean precoMudou(Ingrediente antes, BigDecimal novoPreco, BigDecimal novaQuantidade,
                              UnidadeMedida novaUnidade) {
        return antes.getPrecoCompra().compareTo(novoPreco) != 0
                || antes.getQuantidadeCompra().compareTo(novaQuantidade) != 0
                || antes.getUnidadeMedida() != novaUnidade;
    }

    /**
     * Cria um registro para cada ingrediente que ainda não tem histórico.
     * Idempotente: rodar de novo não cria nada.
     *
     * @return quantidade de registros criados
     */
    @Transactional
    public int registrarFaltantes() {
        List<Ingrediente> semHistorico = historicoPrecoRepository.findIngredientesSemHistorico();
        semHistorico.forEach(this::registrar);
        return semHistorico.size();
    }

    @Transactional(readOnly = true)
    public List<HistoricoPrecoResponse> listar(Long ingredienteId) {
        List<HistoricoPreco> registros = historicoPrecoRepository.findByIngredienteIdOrderByDataRegistroAscIdAsc(
                ingredienteId);
        List<HistoricoPrecoResponse> resposta = new ArrayList<>();
        HistoricoPreco anterior = null;
        BigDecimal referenciaAnterior = null;
        for (HistoricoPreco registro : registros) {
            BigDecimal referencia = precoReferencia(registro.getPrecoCompra(), registro.getQuantidadeCompra(),
                    registro.getUnidadeMedida());
            boolean comparavel = anterior != null
                    && anterior.getUnidadeMedida().getGrandeza() == registro.getUnidadeMedida().getGrandeza();
            BigDecimal variacao = comparavel ? variacao(referenciaAnterior, referencia) : null;
            resposta.add(new HistoricoPrecoResponse(
                    registro.getId(),
                    registro.getDataRegistro(),
                    registro.getPrecoCompra(),
                    registro.getQuantidadeCompra(),
                    registro.getUnidadeMedida(),
                    registro.getUnidadeMedida().getSigla(),
                    referencia,
                    unidadeReferencia(registro.getUnidadeMedida().getGrandeza()).getSigla(),
                    variacao));
            anterior = registro;
            referenciaAnterior = referencia;
        }
        return resposta;
    }

    @Transactional
    public void excluirDoIngrediente(Long ingredienteId) {
        historicoPrecoRepository.excluirDoIngrediente(ingredienteId);
    }

    /** R$ por kg, por L ou por unidade. Ex.: 500 g por R$ 3,00 -> R$ 6,0000/kg. */
    public BigDecimal precoReferencia(BigDecimal preco, BigDecimal quantidade, UnidadeMedida unidade) {
        UnidadeMedida referencia = unidadeReferencia(unidade.getGrandeza());
        BigDecimal quantidadeNaReferencia = calculoCustoService.converter(quantidade, unidade, referencia);
        return preco.divide(quantidadeNaReferencia, CalculoCustoService.ESCALA, RoundingMode.HALF_UP);
    }

    /** Variação percentual: (novo - anterior) / anterior x 100. */
    static BigDecimal variacao(BigDecimal anterior, BigDecimal novo) {
        if (anterior == null || anterior.signum() == 0) {
            return null;
        }
        return novo.subtract(anterior).multiply(CEM).divide(anterior, CalculoCustoService.ESCALA,
                RoundingMode.HALF_UP);
    }

    static UnidadeMedida unidadeReferencia(Grandeza grandeza) {
        return switch (grandeza) {
            case MASSA -> UnidadeMedida.KG;
            case VOLUME -> UnidadeMedida.L;
            case UNIDADE -> UnidadeMedida.UN;
        };
    }
}
