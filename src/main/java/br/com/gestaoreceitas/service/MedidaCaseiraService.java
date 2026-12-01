package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.MedidaCaseiraRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MedidaCaseiraRepository;
import br.com.gestaoreceitas.repository.ReceitaIngredienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Medidas caseiras (conversões cadastradas) dos ingredientes.
 *
 * Regras:
 * - a unidade equivalente precisa ser da mesma grandeza da unidade de compra do
 *   ingrediente (ex.: farinha comprada em KG -> medida em G ou KG), para que o
 *   custo possa ser calculado;
 * - o nome é único por ingrediente;
 * - medida usada em alguma receita não pode ser excluída.
 */
@Service
public class MedidaCaseiraService {

    private final MedidaCaseiraRepository medidaCaseiraRepository;
    private final IngredienteRepository ingredienteRepository;
    private final ReceitaIngredienteRepository receitaIngredienteRepository;

    public MedidaCaseiraService(MedidaCaseiraRepository medidaCaseiraRepository,
                                IngredienteRepository ingredienteRepository,
                                ReceitaIngredienteRepository receitaIngredienteRepository) {
        this.medidaCaseiraRepository = medidaCaseiraRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.receitaIngredienteRepository = receitaIngredienteRepository;
    }

    @Transactional(readOnly = true)
    public List<MedidaCaseira> listarDoIngrediente(Long ingredienteId) {
        return medidaCaseiraRepository.findByIngredienteIdOrderByNomeAsc(ingredienteId);
    }

    @Transactional(readOnly = true)
    public List<MedidaCaseira> listarTodas() {
        return medidaCaseiraRepository.findAllByOrderByNomeAsc();
    }

    @Transactional
    public MedidaCaseira criar(Long ingredienteId, MedidaCaseiraRequest dados) {
        Ingrediente ingrediente = ingredienteRepository.findById(ingredienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ingrediente não encontrado."));
        String nome = Textos.normalizarNome(dados.nome());
        if (medidaCaseiraRepository.existsByIngredienteIdAndNomeIgnoreCase(ingredienteId, nome)) {
            throw new RecursoDuplicadoException("nome", "Este ingrediente já tem uma medida chamada '" + nome + "'.");
        }
        if (!dados.unidadeMedida().isCompativelCom(ingrediente.getUnidadeMedida())) {
            throw new RegraNegocioException("A medida deve ser equivalente a uma quantidade em "
                    + unidadesCompativeis(ingrediente) + ", pois '" + ingrediente.getNome() + "' é comprado em "
                    + ingrediente.getUnidadeMedida().getSigla() + ".");
        }
        return medidaCaseiraRepository.save(new MedidaCaseira(ingrediente, nome, dados.quantidade(),
                dados.unidadeMedida()));
    }

    @Transactional
    public void excluir(Long ingredienteId, Long medidaId) {
        MedidaCaseira medida = medidaCaseiraRepository.findById(medidaId)
                .filter(m -> m.getIngrediente().getId().equals(ingredienteId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Medida caseira não encontrada."));
        long usos = receitaIngredienteRepository.countByMedidaId(medidaId);
        if (usos > 0) {
            throw new ConflitoException("A medida '" + medida.getNome() + "' é usada em " + usos
                    + " receita(s). Troque a unidade nessas receitas antes de excluí-la.");
        }
        medidaCaseiraRepository.delete(medida);
    }

    @Transactional(readOnly = true)
    public long contarDoIngrediente(Long ingredienteId) {
        return medidaCaseiraRepository.countByIngredienteId(ingredienteId);
    }

    @Transactional
    public void excluirDoIngrediente(Long ingredienteId) {
        medidaCaseiraRepository.excluirDoIngrediente(ingredienteId);
    }

    private static String unidadesCompativeis(Ingrediente ingrediente) {
        return switch (ingrediente.getUnidadeMedida().getGrandeza()) {
            case MASSA -> "g ou kg";
            case VOLUME -> "ml ou L";
            case UNIDADE -> "unidades";
        };
    }
}
